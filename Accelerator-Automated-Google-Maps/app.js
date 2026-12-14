"use strict";

const STORAGE_KEY = "livetracker-demo-v1";
const SVG_NS = "http://www.w3.org/2000/svg";
const UPDATE_MS = 2000;
const TRAIL_MAX = 48;

// Demo world: East Africa bounds used to project lat/lng onto the 800x500 SVG.
const BOUNDS = { minLat: -8, maxLat: 4, minLng: 28, maxLng: 42 };
const W = 800, H = 500;

// Simulated start near Kigali, Rwanda.
let position = { lat: -1.9446, lng: 30.1278 };
let speedMps = 0;
let accuracyM = 12;
let lastFix = Date.now();
let updateCount = 0;
let trail = [];
let landmarks = [];
let running = true;
let realMode = false;
let watchId = null;

let settings = loadSettings();

function loadSettings() {
  try {
    const saved = localStorage.getItem(STORAGE_KEY);
    return saved ? JSON.parse(saved) : { follow: true };
  } catch (e) {
    return { follow: true };
  }
}

function saveSettings() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(settings));
  } catch (e) { /* storage unavailable */ }
}

function project(lat, lng) {
  const x = ((lng - BOUNDS.minLng) / (BOUNDS.maxLng - BOUNDS.minLng)) * W;
  const y = ((BOUNDS.maxLat - lat) / (BOUNDS.maxLat - BOUNDS.minLat)) * H;
  return { x, y };
}

function haversineM(a, b) {
  const R = 6371000;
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

function buildMap() {
  const grid = document.getElementById("map-grid");
  for (let i = 1; i < 8; i++) {
    el("line", { x1: i * 100, y1: 0, x2: i * 100, y2: H, stroke: "#16283a", "stroke-width": 1 }, grid);
    el("line", { x1: 0, y1: i * 62.5, x2: W, y2: i * 62.5, stroke: "#16283a", "stroke-width": 1 }, grid);
  }
  // Stylized "Nile" river sweeping down the west side.
  document.getElementById("river").setAttribute(
    "d", "M120,0 C150,120 90,220 150,330 C190,410 170,470 210,500"
  );

  const holder = document.getElementById("landmarks");
  landmarks.forEach((lm) => {
    const p = project(lm.lat, lm.lng);
    const g = el("g", { "data-id": lm.id, style: "cursor:pointer" }, holder);
    el("circle", { cx: p.x, cy: p.y, r: 9, fill: "#fbbf24", stroke: "#0b1420", "stroke-width": 2 }, g);
    const text = el("text", {
      x: p.x + 12, y: p.y - 8, fill: "#e8f1f5", "font-size": 12,
      "font-family": "Segoe UI, sans-serif", "paint-order": "stroke",
      stroke: "#0b1420", "stroke-width": 3
    }, g);
    text.textContent = lm.name;
    g.addEventListener("click", () => focusLandmark(lm));
  });
}

function focusLandmark(lm) {
  position = { lat: lm.lat, lng: lm.lng };
  trail = [];
  render();
}

function render() {
  const p = project(position.lat, position.lng);
  const marker = document.getElementById("marker");
  marker.setAttribute("transform", `translate(${p.x},${p.y})`);

  const svg = document.getElementById("map");
  if (settings.follow) {
    const vw = 260, vh = vw * H / W;
    svg.setAttribute("viewBox", `${p.x - vw / 2} ${p.y - vh / 2} ${vw} ${vh}`);
  } else {
    svg.setAttribute("viewBox", `0 0 ${W} ${H}`);
  }

  const trailEl = document.getElementById("trail");
  trailEl.setAttribute("points",
    trail.map((pt) => { const q = project(pt.lat, pt.lng); return `${q.x},${q.y}`; }).join(" "));

  document.getElementById("stat-lat").textContent = position.lat.toFixed(5);
  document.getElementById("stat-lng").textContent = position.lng.toFixed(5);
  document.getElementById("stat-accuracy").textContent = `${accuracyM.toFixed(1)} m`;
  const ageSec = (Date.now() - lastFix) / 1000;
  document.getElementById("stat-age").textContent = `${ageSec.toFixed(1)} s`;
  document.getElementById("stat-speed").textContent =
    realMode ? `${(speedMps * 3.6).toFixed(1)} km/h` : `${(speedMps * 3.6).toFixed(1)} km/h (sim)`;
  document.getElementById("stat-count").textContent = updateCount;

  renderLandmarks();
}

function renderLandmarks() {
  const list = document.getElementById("landmark-list");
  const sorted = landmarks
    .map((lm) => ({ ...lm, dist: haversineM(position, lm) / 1000 }))
    .sort((a, b) => a.dist - b.dist);
  list.innerHTML = sorted.map((lm) =>
    `<li><span>${lm.name}</span><span class="dist">${lm.dist.toFixed(1)} km</span></li>`).join("");
}

function simulatedStep() {
  // Gentle random walk: ~1-2 m/s drift with occasional pauses.
  const heading = Math.random() * Math.PI * 2;
  const step = 0.000004 + Math.random() * 0.000010; // degrees-ish
  position.lat += Math.cos(heading) * step;
  position.lng += Math.sin(heading) * step * 1.4;
  position.lat = Math.max(BOUNDS.minLat + 0.2, Math.min(BOUNDS.maxLat - 0.2, position.lat));
  position.lng = Math.max(BOUNDS.minLng + 0.2, Math.min(BOUNDS.maxLng - 0.2, position.lng));
  speedMps = 0.5 + Math.random() * 1.8;
  accuracyM = 5 + Math.random() * 25;
}

function tick() {
  if (!running) return;
  if (realMode) return; // geolocation watch drives updates
  simulatedStep();
  lastFix = Date.now();
  updateCount++;
  trail.push({ lat: position.lat, lng: position.lng });
  if (trail.length > TRAIL_MAX) trail.shift();
  render();
}

function setRunning(next) {
  running = next;
  document.getElementById("btn-pause").textContent = running ? "Pause tracking" : "Resume tracking";
  const pill = document.getElementById("mode-pill");
  pill.textContent = realMode ? (running ? "LIVE GPS" : "GPS PAUSED") : (running ? "SIMULATED" : "SIM PAUSED");
  pill.classList.toggle("live", realMode && running);
}

function toggleFollow() {
  settings.follow = !settings.follow;
  saveSettings();
  document.getElementById("btn-follow").textContent = `Follow: ${settings.follow ? "on" : "off"}`;
  document.getElementById("btn-follow").classList.toggle("on", settings.follow);
  render();
}

function enableRealLocation() {
  if (!navigator.geolocation) {
    document.getElementById("location-note").textContent =
      "This browser does not support geolocation. Staying in simulated demo mode.";
    return;
  }
  navigator.geolocation.getCurrentPosition((pos) => {
    realMode = true;
    position = { lat: pos.coords.latitude, lng: pos.coords.longitude };
    accuracyM = pos.coords.accuracy || 20;
    speedMps = pos.coords.speed || 0;
    trail = [];
    lastFix = Date.now();
    updateCount = 0;
    document.getElementById("location-note").textContent =
      "Using your browser's real location (one-shot + watch). Grant permission to continue.";
    document.getElementById("mode-pill").textContent = "LIVE GPS";
    document.getElementById("mode-pill").classList.add("live");
    if (watchId === null) {
      watchId = navigator.geolocation.watchPosition((p) => {
        position = { lat: p.coords.latitude, lng: p.coords.longitude };
        accuracyM = p.coords.accuracy || accuracyM;
        speedMps = p.coords.speed || 0;
        lastFix = Date.now();
        updateCount++;
        trail.push({ lat: position.lat, lng: position.lng });
        if (trail.length > TRAIL_MAX) trail.shift();
        render();
      }, (err) => {
        document.getElementById("location-note").textContent =
          `Location error (${err.code}): ${err.message}. Reverting to simulation.`;
        disableRealLocation();
      }, { enableHighAccuracy: true, maximumAge: 2000 });
    }
    render();
  }, (err) => {
    document.getElementById("location-note").textContent =
      `Could not get your location (${err.message}). Staying in simulated demo mode.`;
  }, { enableHighAccuracy: true, timeout: 10000 });
}

function disableRealLocation() {
  if (watchId !== null) {
    navigator.geolocation.clearWatch(watchId);
    watchId = null;
  }
  realMode = false;
  document.getElementById("mode-pill").textContent = running ? "SIMULATED" : "SIM PAUSED";
  document.getElementById("mode-pill").classList.remove("live");
}

async function init() {
  try {
    const res = await fetch("/api/landmarks");
    landmarks = await res.json();
  } catch (e) {
    landmarks = [];
    console.error("Landmark data unavailable:", e);
  }
  buildMap();

  document.getElementById("btn-pause").addEventListener("click", () => setRunning(!running));
  document.getElementById("btn-follow").addEventListener("click", toggleFollow);
  document.getElementById("btn-real").addEventListener("click", () => {
    if (realMode) { disableRealLocation(); } else { enableRealLocation(); }
  });

  document.getElementById("btn-follow").textContent = `Follow: ${settings.follow ? "on" : "off"}`;
  document.getElementById("btn-follow").classList.toggle("on", settings.follow);
  setRunning(true);

  render();
  setInterval(tick, UPDATE_MS);
}

init();
