"use strict";

const FAV_KEY = "placeguide-favorites-v1";
const RECENT_KEY = "placeguide-recents-v1";
const SVG_NS = "http://www.w3.org/2000/svg";
const W = 800, H = 520;
const BOUNDS = { minLat: -8.5, maxLat: 1.5, minLng: 28.5, maxLng: 41 };
const NEARBY_RADIUS_KM = 50;

const CATEGORY_LABEL = { city: "City", nature: "Nature", culture: "Culture", food: "Market & food" };
const CATEGORY_COLOR = { city: "#4cc9f0", nature: "#7ee787", culture: "#ffd166", food: "#f78fb3" };
const FILTERS = ["all", "city", "nature", "culture", "food", "saved", "recent", "nearby"];

let places = [];
let query = "";
let filter = "all";
let favorites = loadList(FAV_KEY);
let recents = loadList(RECENT_KEY);
let userLoc = null;
let selectedId = null;

function loadList(key) {
  try {
    const saved = JSON.parse(localStorage.getItem(key) || "[]");
    return Array.isArray(saved) ? saved : [];
  } catch (e) { return []; }
}
function saveList(key, value) {
  try { localStorage.setItem(key, JSON.stringify(value)); } catch (e) { /* ignore */ }
}
function escapeHtml(value = "") {
  return String(value).replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
  })[c]);
}
function project(lat, lng) {
  const x = ((lng - BOUNDS.minLng) / (BOUNDS.maxLng - BOUNDS.minLng)) * W;
  const y = ((BOUNDS.maxLat - lat) / (BOUNDS.maxLat - BOUNDS.minLat)) * H;
  return { x, y };
}
function haversineKm(a, b) {
  const R = 6371;
  const dLat = (b.lat - a.lat) * Math.PI / 180;
  const dLng = (b.lng - a.lng) * Math.PI / 180;
  const s = Math.sin(dLat / 2) ** 2 +
    Math.cos(a.lat * Math.PI / 180) * Math.cos(b.lat * Math.PI / 180) *
    Math.sin(dLng / 2) ** 2;
  return 2 * R * Math.asin(Math.sqrt(s));
}
function el(tag, attrs, parent) {
  const node = document.createElementNS(SVG_NS, tag);
  for (const [k, v] of Object.entries(attrs)) node.setAttribute(k, v);
  if (parent) parent.appendChild(node);
  return node;
}

function visiblePlaces() {
  const q = query.trim().toLowerCase();
  let result = places.filter((p) => {
    if (q && !`${p.name} ${p.city} ${p.category}`.toLowerCase().includes(q)) return false;
    if (["city", "nature", "culture", "food"].includes(filter) && p.category !== filter) return false;
    if (filter === "saved" && !favorites.includes(p.id)) return false;
    if (filter === "recent" && !recents.includes(p.id)) return false;
    if (filter === "nearby") {
      if (!userLoc) return false;
      return haversineKm(userLoc, p) <= NEARBY_RADIUS_KM;
    }
    return true;
  });
  if (filter === "recent") {
    result.sort((a, b) => recents.indexOf(a.id) - recents.indexOf(b.id));
  } else if (userLoc) {
    result = result
      .map((p) => ({ p, d: haversineKm(userLoc, p) }))
      .sort((a, b) => a.d - b.d)
      .map((x) => x.p);
  }
  return result;
}

function buildGrid() {
  const grid = document.getElementById("map-grid");
  for (let i = 1; i < 8; i++) {
    el("line", { x1: i * 100, y1: 0, x2: i * 100, y2: H, stroke: "#152a3d", "stroke-width": 1 }, grid);
    el("line", { x1: 0, y1: i * 65, x2: W, y2: i * 65, stroke: "#152a3d", "stroke-width": 1 }, grid);
  }
}

function renderMap() {
  const holder = document.getElementById("markers");
  holder.innerHTML = "";
  const shown = new Set(visiblePlaces().map((p) => p.id));
  places.forEach((p) => {
    const pt = project(p.lat, p.lng);
    const g = el("g", {
      "data-id": p.id,
      opacity: shown.has(p.id) ? 1 : 0.18,
      style: "cursor:pointer"
    }, holder);
    const isSel = p.id === selectedId;
    el("circle", {
      cx: pt.x, cy: pt.y, r: isSel ? 11 : 8,
      fill: CATEGORY_COLOR[p.category] || "#888",
      stroke: isSel ? "#ffffff" : "#0c1a2b",
      "stroke-width": isSel ? 3 : 2
    }, g);
    if (isSel) {
      el("circle", { cx: pt.x, cy: pt.y, r: 18, fill: "none", stroke: "#ffffff", "stroke-width": 1.5, opacity: 0.6 }, g);
    }
    const t = el("text", {
      x: pt.x + 13, y: pt.y + 4, fill: "#e8f1f5", "font-size": 11,
      "font-family": "Segoe UI, sans-serif", "paint-order": "stroke",
      stroke: "#0c1a2b", "stroke-width": 3
    }, g);
    t.textContent = p.name;
    g.addEventListener("click", () => selectPlace(p.id));
  });

  const um = document.getElementById("user-marker");
  if (userLoc) {
    const pt = project(userLoc.lat, userLoc.lng);
    um.setAttribute("transform", `translate(${pt.x},${pt.y})`);
    um.style.display = "";
  } else {
    um.style.display = "none";
  }
}

function selectPlace(id) {
  selectedId = id;
  recents = [id, ...recents.filter((r) => r !== id)].slice(0, 12);
  saveList(RECENT_KEY, recents);
  renderAll();
}

function toggleFavorite(id) {
  if (favorites.includes(id)) favorites = favorites.filter((f) => f !== id);
  else favorites = [...favorites, id];
  saveList(FAV_KEY, favorites);
  renderAll();
}

function renderFilters() {
  const holder = document.getElementById("filters");
  holder.innerHTML = FILTERS.map((f) =>
    `<button class="chip ${filter === f ? "selected" : ""}" data-filter="${f}">${f === "all" ? "All" : CATEGORY_LABEL[f] || (f === "saved" ? "Saved" : f === "recent" ? "Recent" : "Nearby")}</button>`
  ).join("");
  holder.querySelectorAll(".chip").forEach((chip) => {
    chip.addEventListener("click", () => { filter = chip.dataset.filter; renderAll(); });
  });
}

function renderDetail() {
  const box = document.getElementById("detail");
  const p = places.find((x) => x.id === selectedId);
  if (!p) {
    box.innerHTML = `<p class="detail-empty">Select a place on the map or from the list to see details.</p>`;
    return;
  }
  const fav = favorites.includes(p.id);
  const dist = userLoc ? `<div class="detail-dist">${haversineKm(userLoc, p).toFixed(1)} km from your location</div>` : "";
  const dirUrl = `https://www.google.com/maps/dir/?api=1&destination=${p.lat},${p.lng}`;
  box.innerHTML = `
    <h3>${escapeHtml(p.name)}</h3>
    <div class="detail-meta">${escapeHtml(p.city)} · ${CATEGORY_LABEL[p.category]}</div>
    ${dist}
    <p class="detail-desc">${escapeHtml(p.description)}</p>
    <div class="detail-actions">
      <button class="btn ${fav ? "btn-accent" : ""}" id="btn-fav">${fav ? "★ Saved" : "☆ Save"}</button>
      <a class="btn" href="${dirUrl}" target="_blank" rel="noopener">➤ Directions</a>
    </div>`;
  document.getElementById("btn-fav").addEventListener("click", () => toggleFavorite(p.id));
}

function renderList() {
  const shown = visiblePlaces();
  document.getElementById("place-count").textContent = `(${shown.length})`;
  const list = document.getElementById("place-list");
  if (!shown.length) {
    const msg = filter === "saved" ? "No saved places yet. Tap Save on a place to keep it here."
      : filter === "recent" ? "Places you explore will appear here."
      : filter === "nearby" ? `Allow location access to find curated places within ${NEARBY_RADIUS_KM} km.`
      : "No places match this search.";
    list.innerHTML = `<li style="cursor:default;color:var(--muted);font-size:13px">${escapeHtml(msg)}</li>`;
    return;
  }
  list.innerHTML = shown.map((p) => `
    <li data-id="${escapeHtml(p.id)}" class="${p.id === selectedId ? "selected" : ""}">
      <span><span class="place-name">${escapeHtml(p.name)}</span><br /><span class="place-city">${escapeHtml(p.city)}</span></span>
      ${favorites.includes(p.id) ? '<span class="place-fav">★</span>' : ""}
    </li>`).join("");
  list.querySelectorAll("li[data-id]").forEach((li) => {
    li.addEventListener("click", () => selectPlace(li.dataset.id));
  });
}

function renderAll() {
  renderFilters();
  renderMap();
  renderDetail();
  renderList();
}

function enableLocation() {
  if (!navigator.geolocation) {
    document.getElementById("loc-status").textContent = "Geolocation unsupported";
    return;
  }
  navigator.geolocation.getCurrentPosition((pos) => {
    userLoc = { lat: pos.coords.latitude, lng: pos.coords.longitude };
    document.getElementById("loc-status").textContent = "Location on";
    document.getElementById("loc-status").classList.add("on");
    renderAll();
  }, () => {
    document.getElementById("loc-status").textContent = "Permission denied";
  }, { enableHighAccuracy: true, timeout: 10000 });
}

async function init() {
  try {
    const res = await fetch("/api/places");
    places = await res.json();
  } catch (e) {
    console.error("Place catalog unavailable:", e);
  }
  buildGrid();

  document.getElementById("search").addEventListener("input", (e) => {
    query = e.target.value;
    renderMap();
    renderList();
  });
  document.getElementById("btn-my-location").addEventListener("click", enableLocation);

  renderAll();
}

init();
