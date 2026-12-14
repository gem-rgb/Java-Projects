/* Jaza Kikapu — web prototype.
 * Replaces the Firebase-backed Android app with a local demo store:
 * products come from /api/products, cart/orders/donations persist in localStorage.
 */
"use strict";

const LS_KEY = "jaza-kikapu-web-v1";
let products = [];
let partners = [];
let causes = [];
let state = { cart: {}, orders: [], donations: [] };

function loadState() {
  try {
    const raw = localStorage.getItem(LS_KEY);
    if (raw) { state = JSON.parse(raw); return; }
  } catch (e) { /* ignore */ }
  state = { cart: {}, orders: [], donations: [] };
}
function saveState() { localStorage.setItem(LS_KEY, JSON.stringify(state)); }
function uid() { return Date.now().toString(36) + Math.random().toString(36).slice(2, 8); }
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
function productById(id) { return products.find(p => p.id === id); }
function cartCount() {
  return Object.values(state.cart).reduce((a, b) => a + b, 0);
}
function updateBadge() {
  const el = document.getElementById("cartCount");
  if (!el) return;
  el.textContent = String(cartCount());
  el.classList.remove("bump");
  void el.offsetWidth;
  el.classList.add("bump");
}
function cartTotal() {
  return Object.entries(state.cart).reduce((sum, [id, qty]) => {
    const p = productById(id);
    return sum + (p ? p.priceKes * qty : 0);
  }, 0);
}

/* ---------- shop ---------- */
function renderShop() {
  const q = document.getElementById("shopSearch").value.trim().toLowerCase();
  const cat = document.getElementById("shopCat").value;
  const best = document.getElementById("shopBest").checked;
  const grid = document.getElementById("productGrid");
  const list = products.filter(p => {
    if (q && !(p.name + " " + p.description + " " + p.partner).toLowerCase().includes(q)) return false;
    if (cat && p.category !== cat) return false;
    if (best && !p.bestValue) return false;
    return true;
  });
  if (!list.length) {
    grid.innerHTML = `<div class="card" style="grid-column:1/-1"><p class="muted">No products match.</p></div>`;
    return;
  }
  grid.innerHTML = list.map(p => `
    <div class="product-card">
      <div class="ph">${p.category === "Apparel" ? "👕" : p.category === "Home" ? "🏺" : p.category === "Accessories" ? "📿" : "📓"}</div>
      <h3>${esc(p.name)}</h3>
      <span class="muted">${esc(p.partner)}</span>
      <span class="muted">${esc(p.description)}</span>
      <div><strong>${fmtKes(p.priceKes)}</strong> · stock ${p.stock}</div>
      ${p.bestValue ? `<span class="tag best">Best value</span>` : ""}
      <div class="row" style="margin-top:8px">
        ${state.cart[p.id] >= p.stock
          ? `<button class="btn small" disabled>Max in basket (${state.cart[p.id]})</button>`
          : `<button class="btn small" data-add="${p.id}">Add to basket${state.cart[p.id] ? ` (${state.cart[p.id]})` : ""}</button>`}
      </div>
    </div>`).join("");
  grid.querySelectorAll("[data-add]").forEach(b =>
    b.addEventListener("click", () => addToCart(b.dataset.add, b)));
}

function addToCart(id, button) {
  const p = productById(id);
  if (!p) return;
  const current = state.cart[id] || 0;
  if (current + 1 > p.stock) {
    toast(p.name + " is out of stock (max " + p.stock + " in basket).");
    if (button) {
      button.disabled = true;
      button.textContent = "Max in basket";
    }
    return;
  }
  state.cart[id] = current + 1;
  saveState();
  updateBadge();
  renderCart();
  toast(p.name + " added to basket (" + state.cart[id] + " in basket).");
  if (button) {
    button.classList.add("added");
    button.textContent = "Added ✓";
    setTimeout(() => {
      button.classList.remove("added");
      button.disabled = false;
      button.textContent = "Add to basket";
    }, 1200);
  }
}

/* ---------- cart & checkout ---------- */
function renderCart() {
  updateBadge();
  const el = document.getElementById("cartItems");
  const entries = Object.entries(state.cart);
  if (!entries.length) {
    el.innerHTML = `<p class="muted">Your basket is empty. Visit the Shop tab.</p>`;
    document.getElementById("cartTotals").innerHTML = "";
    return;
  }
  el.innerHTML = entries.map(([id, qty]) => {
    const p = productById(id);
    if (!p) return "";
    return `<div class="cart-item">
      <div><strong>${esc(p.name)}</strong><br><span class="muted">${fmtKes(p.priceKes)} each</span></div>
      <div class="qty">
        <button data-dec="${id}">−</button><span>${qty}</span><button data-inc="${id}">+</button>
      </div>
      <div><strong>${fmtKes(p.priceKes * qty)}</strong></div>
      <button class="btn ghost small" data-rm="${id}">Remove</button>
    </div>`;
  }).join("");
  el.querySelectorAll("[data-inc]").forEach(b => {
    b.addEventListener("click", () => {
      const id = b.dataset.inc, p = productById(id);
      if ((state.cart[id] || 0) + 1 <= p.stock) { state.cart[id]++; saveState(); renderCart(); }
      else toast("Not enough stock.");
    });
  });
  el.querySelectorAll("[data-dec]").forEach(b => {
    b.addEventListener("click", () => {
      const id = b.dataset.dec;
      state.cart[id] = Math.max(0, (state.cart[id] || 1) - 1);
      if (!state.cart[id]) delete state.cart[id];
      saveState(); renderCart();
    });
  });
  el.querySelectorAll("[data-rm]").forEach(b => {
    b.addEventListener("click", () => {
      delete state.cart[b.dataset.rm];
      saveState(); renderCart();
    });
  });
  const total = cartTotal();
  const delivery = document.getElementById("coDelivery").value === "Delivery" ? 300 : 0;
  document.getElementById("cartTotals").innerHTML = `
    <div>Subtotal: <strong>${fmtKes(total)}</strong></div>
    <div>Delivery: <strong>${fmtKes(delivery)}</strong></div>
    <div class="grand">Total: ${fmtKes(total + delivery)}</div>`;
}

function placeOrder() {
  const err = document.getElementById("coError");
  err.textContent = "";
  const entries = Object.entries(state.cart);
  if (!entries.length) { err.textContent = "Your basket is empty."; return; }
  const name = document.getElementById("coName").value.trim();
  const phone = document.getElementById("coPhone").value.trim();
  if (name.length < 2) { err.textContent = "Enter your name."; return; }
  const digits = (phone.match(/\d/g) || []).length;
  if (digits < 9 || digits > 15) { err.textContent = "Enter a valid phone number (9–15 digits)."; return; }
  const delivery = document.getElementById("coDelivery").value;
  const pay = document.getElementById("coPay").value;
  const fee = delivery === "Delivery" ? 300 : 0;
  const items = entries.map(([id, qty]) => {
    const p = productById(id);
    return { id, name: p.name, qty, priceKes: p.priceKes, totalKes: p.priceKes * qty };
  });
  // decrement stock (demo inventory)
  entries.forEach(([id, qty]) => { const p = productById(id); if (p) p.stock = Math.max(0, p.stock - qty); });
  const order = {
    id: uid(), placedAt: Date.now(), customer: name, phone,
    delivery, payment: pay, items,
    subtotalKes: cartTotal(), deliveryFeeKes: fee,
    totalKes: cartTotal() + fee,
    status: "Pending"
  };
  state.orders.unshift(order);
  state.cart = {};
  saveState();
  renderCart(); renderOrders();
  toast("Order " + order.id.toUpperCase() + " placed — " + fmtKes(order.totalKes));
}

function renderOrders() {
  const el = document.getElementById("orderList");
  if (!state.orders.length) {
    el.innerHTML = `<div class="card"><p class="muted">No orders yet.</p></div>`;
    return;
  }
  el.innerHTML = state.orders.map(o => `
    <div class="order-card">
      <div class="order-head">
        <strong>Order ${esc(o.id.toUpperCase())}</strong>
        <span class="status ${o.status === "Pending" ? "pending" : "done"}">${esc(o.status)}</span>
      </div>
      <div class="order-meta">
        ${esc(o.customer)} · ${esc(o.phone)} · ${esc(o.delivery)} · ${esc(o.payment)} ·
        ${new Date(o.placedAt).toLocaleString()} · total ${fmtKes(o.totalKes)}
      </div>
      <ul class="muted" style="margin:4px 0 0;padding-left:18px">
        ${o.items.map(i => `<li>${esc(i.qty)} × ${esc(i.name)} — ${fmtKes(i.totalKes)}</li>`).join("")}
      </ul>
      ${o.status === "Pending" ? `<div class="row"><button class="btn small" data-cancel="${o.id}">Cancel order</button></div>` : ""}
    </div>`).join("");
  el.querySelectorAll("[data-cancel]").forEach(b => b.addEventListener("click", () => {
    const o = state.orders.find(x => x.id === b.dataset.cancel);
    if (!o || o.status !== "Pending") return;
    o.items.forEach(i => { const p = productById(i.id); if (p) p.stock += i.qty; });
    o.status = "Cancelled";
    saveState(); renderOrders();
    toast("Order cancelled.");
  }));
}

/* ---------- donations ---------- */
function renderCauses() {
  const el = document.getElementById("causeList");
  el.innerHTML = causes.map(c => `
    <div class="product-card">
      <div class="ph">🤝</div>
      <h3>${esc(c.name)}</h3>
      <span class="muted">${esc(c.description)}</span>
      <div>Suggested: <strong>${fmtKes(c.suggestedKes)}</strong></div>
      <div class="row" style="margin-top:8px">
        <input type="number" id="don-${c.id}" min="1" placeholder="Amount (KES)" style="flex:1">
        <button class="btn small" data-donate="${c.id}">Donate</button>
      </div>
    </div>`).join("");
  el.querySelectorAll("[data-donate]").forEach(b => b.addEventListener("click", () => {
    const amount = parseInt(document.getElementById("don-" + b.dataset.donate).value, 10);
    const cause = causes.find(c => c.id === b.dataset.donate);
    if (!amount || amount <= 0) { toast("Enter a donation amount."); return; }
    state.donations.unshift({
      id: uid(), causeId: cause.id, causeName: cause.name,
      amountKes: amount, at: Date.now(), method: "M-PESA (simulated)"
    });
    saveState();
    renderDonationHistory();
    toast("Donation of " + fmtKes(amount) + " recorded (demo).");
  }));
}

function renderDonationHistory() {
  const el = document.getElementById("donationHistory");
  if (!state.donations.length) {
    el.innerHTML = `<div class="card"><p class="muted">No donations recorded yet.</p></div>`;
    return;
  }
  const total = state.donations.reduce((s, d) => s + d.amountKes, 0);
  el.innerHTML = `<div class="card"><h2>Donation history</h2>
    <p class="muted">${state.donations.length} donation(s) · total ${fmtKes(total)} (demo records only)</p></div>` +
    state.donations.map(d => `
      <div class="order-card">
        <div class="order-head"><strong>${esc(d.causeName)}</strong><span>${fmtKes(d.amountKes)}</span></div>
        <div class="order-meta">${new Date(d.at).toLocaleString()} · ${esc(d.method)}</div>
      </div>`).join("");
}

function renderPartners() {
  document.getElementById("partnerList").innerHTML = partners.map(p => `
    <div class="product-card">
      <div class="ph">🤝</div>
      <h3>${esc(p.name)}</h3>
      <span class="tag best">${esc(p.cause)}</span>
      <span class="muted">${esc(p.description)}</span>
    </div>`).join("");
}

/* ---------- tabs & init ---------- */
function switchTab(name) {
  document.querySelectorAll(".tab").forEach(t => t.classList.toggle("active", t.dataset.tab === name));
  document.querySelectorAll(".panel").forEach(p => p.classList.toggle("active", p.id === "tab-" + name));
}

async function init() {
  loadState();
  try {
    const [pr, pa] = await Promise.all([
      fetch("/api/products").then(r => r.json()),
      fetch("/api/partners").then(r => r.json())
    ]);
    products = pr.products || [];
    partners = pa.partners || [];
    causes = pa.causes || [];
  } catch (e) { products = []; partners = []; causes = []; }

  const cats = [...new Set(products.map(p => p.category))];
  document.getElementById("shopCat").innerHTML =
    `<option value="">All categories</option>` + cats.map(c => `<option>${esc(c)}</option>`).join("");

  document.querySelectorAll(".tab").forEach(t =>
    t.addEventListener("click", () => switchTab(t.dataset.tab)));
  ["shopSearch", "shopCat", "shopBest"].forEach(id =>
    document.getElementById(id).addEventListener("input", renderShop));
  document.getElementById("shopBest").addEventListener("change", renderShop);
  document.getElementById("coDelivery").addEventListener("change", renderCart);
  document.getElementById("coBtn").addEventListener("click", placeOrder);
  document.getElementById("resetBtn").addEventListener("click", () => {
    if (confirm("Reset all demo data? This clears the basket, orders, and donations.")) {
      localStorage.removeItem(LS_KEY);
      location.reload();
    }
  });

  renderShop();
  renderCart();
  renderOrders();
  renderCauses();
  renderDonationHistory();
  renderPartners();
}

document.addEventListener("DOMContentLoaded", init);
