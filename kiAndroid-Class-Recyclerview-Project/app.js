"use strict";

const STORAGE_KEY = "recyclerview-demo-v1";

let people = [];
let query = "";
let showDeleted = false;
let createdHolders = 0;
let totalBinds = 0;

const state = loadState();

function loadState() {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || "null");
    return saved || { verified: [], deleted: [] };
  } catch (error) {
    console.error("Could not read saved RecyclerView demo state:", error);
    return { verified: [], deleted: [] };
  }
}
function saveState() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  } catch (error) {
    console.error("Could not save RecyclerView demo state:", error);
    toast("Your browser couldn't save this change.");
  }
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

// ---------- RecyclerView-style adapter ----------
// PersonViewHolder ~ RecyclerView.ViewHolder: caches child view refs once.
class PersonViewHolder {
  constructor(card) {
    this.card = card;
    this.avatar = card.querySelector(".avatar");
    this.name = card.querySelector(".card-name");
    this.phone = card.querySelector(".card-phone");
    this.badge = card.querySelector(".card-badge");
    this.verifyBtn = card.querySelector(".btn-verify");
    this.deleteBtn = card.querySelector(".btn-delete");
    this.restoreBtn = card.querySelector(".btn-restore");
    this.index = -1;
  }
}

// RecyclerAdapter ~ RecyclerView.Adapter: creates/binds holders, never touches data directly.
class RecyclerAdapter {
  constructor(container) {
    this.container = container;
    this.holders = [];
    this.data = [];
    this.onItemClick = null;
    this.onVerify = null;
    this.onDelete = null;
    this.onRestore = null;
  }

  // onCreateViewHolder()
  onCreateViewHolder() {
    const card = document.createElement("article");
    card.className = "person-card";
    card.innerHTML = `
      <div class="card-top">
        <span class="avatar"></span>
        <div>
          <div class="card-name"></div>
          <div class="card-phone"></div>
        </div>
        <div class="card-meta"><span class="card-badge"></span></div>
      </div>
      <div class="card-actions">
        <button class="btn btn-verify">✓ Verify</button>
        <button class="btn btn-delete">✕ Delete</button>
        <button class="btn btn-restore" style="display:none">↺ Restore</button>
      </div>`;
    const holder = new PersonViewHolder(card);
    this.holders.push(holder);
    createdHolders++;
    card.addEventListener("click", (e) => this.handleClick(e, holder));
    this.container.appendChild(card);
    return holder;
  }

  // onBindViewHolder()
  onBindViewHolder(holder, index) {
    const p = this.data[index];
    const verified = state.verified.includes(p.name);
    const deleted = state.deleted.includes(p.name);
    holder.avatar.textContent = initials(p.name);
    holder.avatar.className = `avatar ${p.avatar || "mint"}`;
    holder.name.textContent = p.name;
    holder.phone.textContent = p.phone;
    holder.badge.innerHTML = deleted
      ? '<span class="deleted-tag">Deleted</span>'
      : verified ? '<span class="verify-badge">Verified</span>' : "";
    holder.card.classList.toggle("verified", verified);
    holder.card.classList.toggle("deleted", deleted);
    holder.verifyBtn.style.display = deleted ? "none" : "";
    holder.deleteBtn.style.display = deleted ? "none" : "";
    holder.restoreBtn.style.display = deleted ? "" : "none";
    holder.index = index;
    totalBinds++;
  }

  // notifyDataSetChanged()
  setData(data) {
    this.data = data;
    while (this.holders.length < data.length) this.onCreateViewHolder();
    this.holders.forEach((h, i) => {
      if (i < data.length) {
        h.card.style.display = "";
        this.onBindViewHolder(h, i);
      } else {
        h.card.style.display = "none";
        h.index = -1;
      }
    });
    this.updateStats();
  }

  updateStats() {
    document.getElementById("stat-items").textContent = `${this.data.length} cards`;
    document.getElementById("stat-held").textContent = `${this.holders.length} holders`;
    document.getElementById("stat-bound").textContent = `${totalBinds} binds`;
  }

  handleClick(e, holder) {
    if (holder.index < 0) return;
    const p = this.data[holder.index];
    if (e.target.closest(".btn-verify")) this.onVerify && this.onVerify(p);
    else if (e.target.closest(".btn-delete")) this.onDelete && this.onDelete(p);
    else if (e.target.closest(".btn-restore")) this.onRestore && this.onRestore(p);
    else this.onItemClick && this.onItemClick(p);
  }
}

// ---------- Adapter callbacks (like MainActivity's listener interface) ----------
const adapter = new RecyclerAdapter(document.getElementById("card-list"));
adapter.onItemClick = (p) => toast(`${p.name} clicked`);
adapter.onVerify = (p) => {
  if (!state.verified.includes(p.name)) state.verified.push(p.name);
  saveState();
  toast(`${p.name} verified`);
  refresh();
};
adapter.onDelete = (p) => {
  if (!state.deleted.includes(p.name)) state.deleted.push(p.name);
  saveState();
  toast(`${p.name} deleted`);
  refresh();
};
adapter.onRestore = (p) => {
  state.deleted = state.deleted.filter((n) => n !== p.name);
  saveState();
  toast(`${p.name} restored`);
  refresh();
};

function visibleData() {
  const q = query.trim().toLowerCase();
  return people.filter((p) => {
    const isDeleted = state.deleted.includes(p.name);
    if (isDeleted && !showDeleted) return false;
    if (q && !`${p.name} ${p.phone}`.toLowerCase().includes(q)) return false;
    return true;
  });
}

function refresh() {
  adapter.setData(visibleData());
  const empty = document.querySelector(".empty-state");
  if (adapter.data.length === 0) {
    if (!empty) {
      const div = document.createElement("div");
      div.className = "empty-state";
      div.textContent = "No people to show — try clearing the search or showing deleted cards.";
      document.getElementById("card-list").appendChild(div);
    }
  } else if (empty) {
    empty.remove();
  }
}

async function init() {
  try {
    const res = await fetch("/api/people");
    people = await res.json();
  } catch (e) {
    console.error("People data unavailable:", e);
  }

  document.getElementById("search").addEventListener("input", (e) => {
    query = e.target.value;
    refresh();
  });
  document.getElementById("show-deleted").addEventListener("change", (e) => {
    showDeleted = e.target.checked;
    refresh();
  });
  document.getElementById("btn-reset").addEventListener("click", () => {
    state.verified = [];
    state.deleted = [];
    saveState();
    toast("Demo state reset");
    refresh();
  });

  refresh();
}

init();
