"use strict";

const STORAGE_KEY = "listviewdemo-state-v1";
const ROW_H = 78;

let contacts = [];
let state = loadState();
let viewsCreated = 0;
let binds = 0;

function loadState() {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || "null");
    return saved || { lastClicked: null };
  } catch (e) { return { lastClicked: null }; }
}
function saveState() {
  try { localStorage.setItem(STORAGE_KEY, JSON.stringify(state)); } catch (e) {}
}
function escapeHtml(value = "") {
  return String(value).replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
  })[c]);
}
function initials(name) {
  return name.split(/\s+/).map((w) => w[0]).join("").slice(0, 2).toUpperCase();
}
let toastTimer = null;
function toast(message) {
  const t = document.getElementById("toast");
  t.textContent = message;
  t.classList.remove("hidden");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => t.classList.add("hidden"), 2200);
}

function renderStats() {
  document.getElementById("stat-items").textContent = `${contacts.length} items`;
  document.getElementById("stat-views").textContent =
    `${viewsCreated} views · ${binds} binds`;
}

// ---------- Simple list: ArrayAdapter equivalent ----------
function renderSimpleList() {
  const list = document.getElementById("simple-list");
  list.innerHTML = contacts.map((c, i) =>
    `<li data-i="${i}">${escapeHtml(c.name)}</li>`).join("");
  list.querySelectorAll("li").forEach((li) => {
    li.addEventListener("click", () => {
      const c = contacts[Number(li.dataset.i)];
      rememberClick(c);
      toast(`${c.name} clicked`);
    });
  });
}

// ---------- Custom list: BaseAdapter + ViewHolder + recycling ----------
const customList = document.getElementById("custom-list");
const rowPool = []; // recycled "convertView" rows

function makeRow() {
  const li = document.createElement("li");
  li.className = "custom-row";
  li.style.position = "absolute";
  li.style.left = "0";
  li.style.right = "0";
  li.innerHTML = `
    <span class="avatar"></span>
    <span class="row-body">
      <span class="row-name"></span><br />
      <span class="row-phone"></span>
    </span>
    <span class="row-badge">ViewHolder</span>`;
  // ViewHolder: cache child references once, like findViewById in getView().
  const holder = {
    avatar: li.querySelector(".avatar"),
    name: li.querySelector(".row-name"),
    phone: li.querySelector(".row-phone"),
    badge: li.querySelector(".row-badge"),
    index: -1,
  };
  li._holder = holder;
  viewsCreated++;
  return li;
}

function bindRow(li, index) {
  const holder = li._holder;
  const c = contacts[index];
  holder.avatar.textContent = initials(c.name);
  holder.avatar.className = `avatar ${c.avatar || "mint"}`;
  holder.name.textContent = c.name;
  holder.phone.textContent = c.phone;
  holder.index = index;
  li.dataset.index = index;
  li.style.top = `${index * ROW_H}px`;
  binds++;
}

function renderWindow() {
  const scrollTop = customList.scrollTop;
  const viewH = customList.clientHeight || 560;
  const start = Math.max(0, Math.floor(scrollTop / ROW_H) - 1);
  const end = Math.min(contacts.length, Math.ceil((scrollTop + viewH) / ROW_H) + 1);
  const needed = end - start;

  // Grow pool if needed (convertView == null → inflate new row).
  while (rowPool.length < needed) {
    const li = makeRow();
    li.addEventListener("click", onCustomClick);
    customList.appendChild(li);
    rowPool.push(li);
  }

  // Reuse pooled rows for the visible range (convertView != null path).
  rowPool.forEach((li, i) => {
    if (i < needed) {
      const index = start + i;
      bindRow(li, index);
      li.style.display = "";
    } else {
      li.style.display = "none";
      li._holder.index = -1;
    }
  });
  renderStats();
}

function onCustomClick(e) {
  const li = e.target.closest(".custom-row");
  if (!li) return;
  const index = Number(li.dataset.index);
  const c = contacts[index];
  rememberClick(c);
  toast(`Name is ${c.name} and Phone is ${c.phone}`);
}

function rememberClick(c) {
  state.lastClicked = { name: c.name, phone: c.phone, at: new Date().toISOString() };
  saveState();
  renderLastClicked();
}

function renderLastClicked() {
  const el = document.getElementById("stat-last");
  if (!el) return;
  el.textContent = state.lastClicked
    ? `last: ${state.lastClicked.name}`
    : "last: —";
}

async function init() {
  // stats-mini gets a third chip for last click
  const stats = document.querySelector(".stats-mini");
  const last = document.createElement("span");
  last.id = "stat-last";
  stats.appendChild(last);

  try {
    const res = await fetch("/api/contacts");
    contacts = await res.json();
  } catch (e) {
    console.error("Contact data unavailable:", e);
  }

  customList.style.position = "relative";
  customList.innerHTML = "";
  const spacer = document.createElement("li");
  spacer.id = "custom-spacer";
  spacer.setAttribute("aria-hidden", "true");
  spacer.style.position = "relative";
  spacer.style.height = `${contacts.length * ROW_H}px`;
  spacer.style.listStyle = "none";
  customList.appendChild(spacer);

  renderSimpleList();
  renderWindow();
  renderLastClicked();
  renderStats();

  customList.addEventListener("scroll", renderWindow, { passive: true });
  window.addEventListener("resize", renderWindow);
}

init();
