/* Jaza Kikapu Admin — web prototype.
 * Mirrors the Android admin app: product catalog management (add/edit/delete),
 * an "inventory photo" placeholder (local data-URL instead of Firebase Storage),
 * and orders/items tracking seeded from /api/orders.
 */
"use strict";

const LS_KEY = "jaza-kikapu-admin-web-v1";
let seedProducts = [];
let seedOrders = [];
let state = { products: [], orders: [] };
let editingId = null;
let photoDataUrl = null;

function loadState() {
  try {
    const raw = localStorage.getItem(LS_KEY);
    if (raw) { state = JSON.parse(raw); return; }
  } catch (e) { /* ignore */ }
  state = { products: seedProducts.map(p => ({ ...p })), orders: [] };
}
function saveState() { localStorage.setItem(LS_KEY, JSON.stringify(state)); }
function uid() { return "p" + Date.now().toString(36) + Math.random().toString(36).slice(2, 6); }
function fmtKes(n) { return "KES " + Number(n).toLocaleString("en-KE"); }
function esc(s) {
  return String(s).replace(/[&<>"']/g, c =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}
function toast(msg) {
  const t = document.getElementById("toast");
  t.textContent = msg; t.classList.remove("hidden");
  clearTimeout(toast._t);
  toast._t = setTimeout(() => t.classList.add("hidden"), 2600);
}
function stockBadge(stock) {
  const cls = stock <= 0 ? "out" : stock <= 10 ? "low" : "ok";
  const label = stock <= 0 ? "Out of stock" : stock <= 10 ? "Low stock" : "In stock";
  return `<span class="badge-stock ${cls}">${label}</span> ${stock}`;
}
function categoryIcon(p) {
  return p.category === "Apparel" ? "👕" : p.category === "Home" ? "🏺"
    : p.category === "Accessories" ? "📿" : p.category === "Stationery" ? "📓" : "📦";
}

/* ---------- products ---------- */
function renderProducts() {
  const q = document.getElementById("pSearch").value.trim().toLowerCase();
  const cat = document.getElementById("pCat").value;
  const rows = state.products.filter(p => {
    if (q && !(p.name + " " + p.partner + " " + p.category + " " + p.description).toLowerCase().includes(q)) return false;
    if (cat && p.category !== cat) return false;
    return true;
  });
  const tbody = document.getElementById("productRows");
  if (!rows.length) {
    tbody.innerHTML = `<tr><td colspan="7" class="muted">No products match.</td></tr>`;
    return;
  }
  tbody.innerHTML = rows.map(p => `
    <tr>
      <td><div class="thumb">${p.photo ? `<img src="${p.photo}" alt="">` : categoryIcon(p)}</div></td>
      <td><strong>${esc(p.name)}</strong><br><span class="muted" style="font-size:.78rem">${esc(p.description || "")}</span></td>
      <td>${esc(p.category)}${p.bestValue ? ' <span class="badge-stock ok">Best value</span>' : ""}</td>
      <td>${esc(p.partner || "—")}</td>
      <td>${fmtKes(p.priceKes)}</td>
      <td>${stockBadge(p.stock)}</td>
      <td style="white-space:nowrap">
        <button class="btn small ghost" data-edit="${p.id}">Edit</button>
        <button class="btn small danger" data-del="${p.id}">Delete</button>
      </td>
    </tr>`).join("");
  tbody.querySelectorAll("[data-edit]").forEach(b =>
    b.addEventListener("click", () => editProduct(b.dataset.edit)));
  tbody.querySelectorAll("[data-del]").forEach(b =>
    b.addEventListener("click", () => deleteProduct(b.dataset.del)));
}

function editProduct(id) {
  const p = state.products.find(x => x.id === id);
  if (!p) return;
  editingId = id;
  document.getElementById("formTitle").textContent = "Edit product";
  document.getElementById("fName").value = p.name || "";
  document.getElementById("fPrice").value = p.priceKes ?? "";
  document.getElementById("fStock").value = p.stock ?? "";
  document.getElementById("fCat").value = p.category || "Other";
  document.getElementById("fPartner").value = p.partner || "";
  document.getElementById("fDesc").value = p.description || "";
  document.getElementById("fBest").checked = !!p.bestValue;
  photoDataUrl = p.photo || null;
  renderPhotoPreview();
  switchTab("add");
}

function deleteProduct(id) {
  const p = state.products.find(x => x.id === id);
  if (!p) return;
  if (!confirm(`Delete "${p.name}" from the catalog?`)) return;
  state.products = state.products.filter(x => x.id !== id);
  saveState();
  renderProducts();
  toast("Product deleted.");
}

function clearForm() {
  editingId = null;
  photoDataUrl = null;
  ["fName","fPrice","fStock","fPartner","fDesc"].forEach(id => document.getElementById(id).value = "");
  document.getElementById("fCat").value = "Apparel";
  document.getElementById("fBest").checked = false;
  document.getElementById("fPhoto").value = "";
  document.getElementById("photoPreview").classList.add("hidden");
  document.getElementById("formTitle").textContent = "Add product";
}

function renderPhotoPreview() {
  const el = document.getElementById("photoPreview");
  if (photoDataUrl) {
    el.innerHTML = `<img src="${photoDataUrl}" alt="Inventory photo preview">`;
    el.classList.remove("hidden");
  } else {
    el.innerHTML = "";
    el.classList.add("hidden");
  }
}

function saveProduct() {
  const err = document.getElementById("formError");
  err.textContent = "";
  const name = document.getElementById("fName").value.trim();
  const price = parseInt(document.getElementById("fPrice").value, 10);
  const stock = parseInt(document.getElementById("fStock").value, 10);
  const category = document.getElementById("fCat").value;
  const partner = document.getElementById("fPartner").value.trim();
  const desc = document.getElementById("fDesc").value.trim();
  const best = document.getElementById("fBest").checked;
  // Mirrors AddProductActivity validation: name, amount, description required.
  if (name.length < 2) { err.textContent = "Please enter name."; document.getElementById("fName").focus(); return; }
  if (isNaN(price) || price < 0) { err.textContent = "Please enter a valid amount."; document.getElementById("fPrice").focus(); return; }
  if (isNaN(stock) || stock < 0) { err.textContent = "Please enter a valid stock count."; document.getElementById("fStock").focus(); return; }
  if (desc.length < 3) { err.textContent = "Please enter description."; document.getElementById("fDesc").focus(); return; }
  const product = {
    id: editingId || uid(),
    name, priceKes: price, stock, category, partner,
    description: desc, bestValue: best, photo: photoDataUrl
  };
  if (editingId) {
    const i = state.products.findIndex(x => x.id === editingId);
    if (i >= 0) state.products[i] = product;
  } else {
    state.products.push(product);
  }
  saveState();
  clearForm();
  renderProducts();
  switchTab("products");
  toast(editingId ? "Product updated." : "Product added.");
}

/* ---------- orders ---------- */
function mergeOrders() {
  // Merge seeded demo orders with customer-app orders (key jaza-kikapu-web-v1)
  // and re-apply any status changes the admin already saved.
  const savedStatus = {};
  (state.orders || []).forEach(o => { savedStatus[String(o.id)] = o.status; });
  const merged = seedOrders.map(o => ({ ...o, status: savedStatus[String(o.id)] || o.status }));
  try {
    const raw = localStorage.getItem("jaza-kikapu-web-v1");
    if (raw) {
      const customer = JSON.parse(raw);
      (customer.orders || []).forEach(o => merged.unshift({
        id: o.id, customer: o.customer, phone: o.phone,
        placedAt: new Date(o.placedAt).toISOString(),
        items: (o.items || []).map(i => ({ name: i.name, qty: i.qty, priceKes: i.priceKes })),
        totalKes: o.totalKes, payment: o.payment,
        status: savedStatus[String(o.id)] || (o.status === "Cancelled" ? "Cancelled" : "Pending")
      }));
    }
  } catch (e) { /* ignore */ }
  state.orders = merged;
}

function renderOrders() {
  const q = document.getElementById("oSearch").value.trim().toLowerCase();
  const st = document.getElementById("oStatus").value;
  const list = state.orders.filter(o => {
    if (st && o.status !== st) return false;
    if (!q) return true;
    return (o.customer + " " + o.id + " " + o.items.map(i => i.name).join(" "))
      .toLowerCase().includes(q);
  });
  const el = document.getElementById("orderList");
  if (!list.length) {
    el.innerHTML = `<div class="card"><p class="muted">No orders found.</p></div>`;
    return;
  }
  el.innerHTML = list.map(o => `
    <div class="order-card">
      <div class="order-head">
        <strong>Order ${esc(String(o.id).toUpperCase())}</strong>
        <span class="status ${esc(o.status)}">${esc(o.status)}</span>
      </div>
      <div class="order-meta">
        ${esc(o.customer)} · ${esc(o.phone || "—")} · ${esc(o.payment || "—")} ·
        ${esc(o.placedAt || "")} · total ${fmtKes(o.totalKes)}
      </div>
      <ul class="muted" style="margin:4px 0 0;padding-left:18px">
        ${o.items.map(i => `<li>${esc(i.qty)} × ${esc(i.name)} — ${fmtKes(i.priceKes * i.qty)}</li>`).join("")}
      </ul>
      ${o.status === "Pending" ? `<div class="row"><button class="btn small" data-ship="${esc(o.id)}">Mark shipped</button>
        <button class="btn small ghost" data-deliver="${esc(o.id)}">Mark delivered</button></div>` : ""}
    </div>`).join("");
  el.querySelectorAll("[data-ship]").forEach(b => b.addEventListener("click", () => setOrderStatus(b.dataset.ship, "Shipped")));
  el.querySelectorAll("[data-deliver]").forEach(b => b.addEventListener("click", () => setOrderStatus(b.dataset.deliver, "Delivered")));
}

function setOrderStatus(id, status) {
  const o = state.orders.find(x => String(x.id) === String(id));
  if (!o) return;
  o.status = status;
  saveState();
  renderOrders();
  toast("Order marked " + status.toLowerCase() + ".");
}

/* ---------- tabs & init ---------- */
function switchTab(name) {
  document.querySelectorAll(".tab").forEach(t => t.classList.toggle("active", t.dataset.tab === name));
  document.querySelectorAll(".panel").forEach(p => p.classList.toggle("active", p.id === "tab-" + name));
}

async function init() {
  try {
    const [pr, or] = await Promise.all([
      fetch("/api/products").then(r => r.json()),
      fetch("/api/orders").then(r => r.json())
    ]);
    seedProducts = pr.products || [];
    seedOrders = or.orders || [];
  } catch (e) { seedProducts = []; seedOrders = []; }
  loadState();
  mergeOrders();

  const cats = [...new Set([...seedProducts.map(p => p.category), "Other"])];
  document.getElementById("pCat").innerHTML =
    `<option value="">All categories</option>` + cats.map(c => `<option>${esc(c)}</option>`).join("");
  const statuses = ["Pending", "Shipped", "Delivered", "Cancelled"];
  document.getElementById("oStatus").innerHTML =
    `<option value="">All statuses</option>` + statuses.map(s => `<option>${s}</option>`).join("");

  document.querySelectorAll(".tab").forEach(t =>
    t.addEventListener("click", () => switchTab(t.dataset.tab)));
  document.getElementById("pSearch").addEventListener("input", renderProducts);
  document.getElementById("pCat").addEventListener("change", renderProducts);
  document.getElementById("oSearch").addEventListener("input", renderOrders);
  document.getElementById("oStatus").addEventListener("change", renderOrders);
  document.getElementById("fSave").addEventListener("click", saveProduct);
  document.getElementById("fReset").addEventListener("click", () => { clearForm(); toast("Form cleared."); });
  document.getElementById("fPhoto").addEventListener("change", e => {
    const file = e.target.files && e.target.files[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      // Downscale-ish guard: keep data URLs modest for localStorage.
      const img = new Image();
      img.onload = () => {
        const canvas = document.createElement("canvas");
        const scale = Math.min(1, 400 / Math.max(img.width, img.height));
        canvas.width = Math.round(img.width * scale);
        canvas.height = Math.round(img.height * scale);
        canvas.getContext("2d").drawImage(img, 0, 0, canvas.width, canvas.height);
        photoDataUrl = canvas.toDataURL("image/jpeg", 0.7);
        renderPhotoPreview();
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });
  document.getElementById("resetBtn").addEventListener("click", () => {
    if (confirm("Reset demo data? This restores the seeded catalog and clears admin edits.")) {
      localStorage.removeItem(LS_KEY);
      location.reload();
    }
  });

  renderProducts();
  renderOrders();
}

document.addEventListener("DOMContentLoaded", init);
