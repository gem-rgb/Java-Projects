"use strict";

const STORAGE_KEY = "vehicle-tracking-algorithm-v1";
const SVG_NS = "http://www.w3.org/2000/svg";
const H3_RESOLUTION = 8;
const UPDATE_MS = 2000;
const ROUTE_REFRESH_MS = 15000;
const TRAIL_MAX = 42;
const BOUNDS = { minLat: -1.405, maxLat: -1.18, minLng: 36.68, maxLng: 36.97 };
const WIDTH = 800;
const HEIGHT = 520;
const DESTINATIONS = {
  cbd: { id: "cbd", name: "Nairobi CBD", lat: -1.2864, lng: 36.8172 },
  westlands: { id: "westlands", name: "Westlands", lat: -1.2676, lng: 36.8108 },
  "upper-hill": { id: "upper-hill", name: "Upper Hill", lat: -1.3007, lng: 36.8135 },
  jkia: { id: "jkia", name: "Jomo Kenyatta Airport", lat: -1.3192, lng: 36.9275 },
  karen: { id: "karen", name: "Karen", lat: -1.3197, lng: 36.7081 },
  kasarani: { id: "kasarani", name: "Kasarani", lat: -1.2218, lng: 36.8975 }
};
const ROUTE_VARIANTS = [
  { id: "main", name: "Main road", roads: "primary-road corridor", distanceFactor: 1.08, baseKph: 35, congestion: 0.66 },
  { id: "alternate", name: "Alternate", roads: "alternate corridor", distanceFactor: 1.22, baseKph: 43, congestion: 0.35 },
  { id: "bypass", name: "Bypass option", roads: "bypass corridor", distanceFactor: 1.48, baseKph: 58, congestion: 0.17 }
];
const ROAD_PATHS = [
  { className: "road-edge", d: "M85 450 C180 375 225 330 310 280 S470 195 720 70" },
  { className: "road-major", d: "M85 450 C180 375 225 330 310 280 S470 195 720 70" },
  { className: "road-edge", d: "M80 120 C210 165 260 195 365 260 S550 370 735 435" },
  { className: "road-major", d: "M80 120 C210 165 260 195 365 260 S550 370 735 435" },
  { className: "road-secondary", d: "M180 505 C245 405 300 340 350 275 S445 175 495 20" },
  { className: "road-secondary", d: "M22 310 C200 300 270 285 365 260 S555 245 780 250" },
  { className: "road-secondary", d: "M160 35 C225 130 285 190 365 260 S495 355 640 490" },
  { className: "road-secondary", d: "M25 210 C175 220 270 235 365 260 S560 300 775 330" }
];

let position = { lat: -1.2864, lng: 36.8172 };
let speedMps = 0;
let accuracyM = 14;
let lastFix = Date.now();
let updateCount = 0;
let trail = [];
let landmarks = [];
let running = true;
let realMode = false;
let watchId = null;
let h3 = null;
let currentCell = null;
let selectedRouteId = null;
let lastBestRouteId = null;
let lastRouteRefresh = 0;
let routeOptions = [];
let selectedRating = 0;
let toastTimer = null;
let settings = loadSettings();

function loadSettings() {
  try {
    const saved = localStorage.getItem(STORAGE_KEY);
    return saved ? { alertsEnabled: false, ...(saved ? JSON.parse(saved) : {}) } : { alertsEnabled: false };
  } catch (error) {
    console.warn("Saved preferences could not be read:", error);
    return { alertsEnabled: false };
  }
}

function saveSettings() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(settings));
  } catch (error) {
    console.warn("Preferences could not be saved:", error);
  }
}

function project(lat, lng) {
  return {
    x: ((lng - BOUNDS.minLng) / (BOUNDS.maxLng - BOUNDS.minLng)) * WIDTH,
    y: ((BOUNDS.maxLat - lat) / (BOUNDS.maxLat - BOUNDS.minLat)) * HEIGHT
  };
}

function haversineKm(a, b) {
  const earthRadiusKm = 6371;
  const dLat = (b.lat - a.lat) * Math.PI / 180;
  const dLng = (b.lng - a.lng) * Math.PI / 180;
  const value = Math.sin(dLat / 2) ** 2 +
    Math.cos(a.lat * Math.PI / 180) * Math.cos(b.lat * Math.PI / 180) *
    Math.sin(dLng / 2) ** 2;
  return earthRadiusKm * 2 * Math.atan2(Math.sqrt(value), Math.sqrt(1 - value));
}

function svgElement(tag, attributes, parent) {
  const node = document.createElementNS(SVG_NS, tag);
  for (const [name, value] of Object.entries(attributes)) node.setAttribute(name, value);
  if (parent) parent.appendChild(node);
  return node;
}

function buildMap() {
  const grid = document.getElementById("map-grid");
  for (let x = 80; x < WIDTH; x += 80) {
    svgElement("line", { x1: x, y1: 0, x2: x, y2: HEIGHT, class: "grid-line" }, grid);
  }
  for (let y = 40; y < HEIGHT; y += 70) {
    svgElement("line", { x1: 0, y1: y, x2: WIDTH, y2: y, class: "grid-line" }, grid);
  }

  const roads = document.getElementById("roads");
  ROAD_PATHS.forEach((road) => svgElement("path", { d: road.d, class: road.className }, roads));
  [
    { text: "NAIROBI", x: 320, y: 233, className: "area-label" },
    { text: "WESTLANDS", x: 178, y: 112, className: "road-label" },
    { text: "NGONG ROAD", x: 519, y: 376, className: "road-label" },
    { text: "MOMBASA ROAD", x: 550, y: 190, className: "road-label" },
    { text: "SOUTHERN BYPASS", x: 199, y: 445, className: "road-label" }
  ].forEach((label) => {
    const text = svgElement("text", { x: label.x, y: label.y, class: label.className }, roads);
    text.textContent = label.text;
  });
}

function buildLandmarks() {
  const holder = document.getElementById("landmarks");
  holder.replaceChildren();
  landmarks.forEach((landmark) => {
    const point = project(landmark.lat, landmark.lng);
    svgElement("circle", { cx: point.x, cy: point.y, r: 5, class: "landmark-dot" }, holder);
    const label = svgElement("text", {
      x: point.x + 8,
      y: point.y - 7,
      class: "landmark-text"
    }, holder);
    label.textContent = landmark.name;
  });
}

function drawH3Cells() {
  const started = performance.now();
  const holder = document.getElementById("h3-cells");
  holder.replaceChildren();
  if (!h3) return;

  currentCell = h3.latLngToCell(position.lat, position.lng, H3_RESOLUTION);
  const cells = h3.gridDisk(currentCell, 1);
  cells.forEach((cell) => {
    const points = h3.cellToBoundary(cell)
      .map(([lat, lng]) => {
        const point = project(lat, lng);
        return `${point.x},${point.y}`;
      })
      .join(" ");
    svgElement("polygon", {
      points,
      class: cell === currentCell ? "h3-cell current" : "h3-cell",
      "data-cell": cell
    }, holder);
  });
  const elapsed = performance.now() - started;
  document.getElementById("stat-cell").textContent = currentCell;
  document.getElementById("index-timing").textContent = `Cell lookup: ${elapsed.toFixed(2)} ms · k-ring 1 (${cells.length} cells)`;
}

function updateRouteOptions() {
  const started = performance.now();
  const destination = DESTINATIONS[document.getElementById("destination").value];
  const distanceKm = haversineKm(position, destination);
  const trafficWave = Math.sin(Math.floor(Date.now() / 30000) * 0.83);
  routeOptions = ROUTE_VARIANTS.map((variant, index) => {
    const congestion = Math.max(0.08, Math.min(0.92, variant.congestion + trafficWave * (0.13 + index * 0.035)));
    const speedKph = Math.max(8, variant.baseKph * (1 - congestion * 0.68));
    const distance = distanceKm * variant.distanceFactor;
    return {
      ...variant,
      distance,
      congestion,
      etaMinutes: Math.max(1, Math.round((distance / speedKph) * 60)),
      trafficLabel: congestion > 0.58 ? "Heavy traffic" : congestion > 0.32 ? "Moderate traffic" : "Moving well"
    };
  });

  const best = routeOptions.reduce((bestOption, option) =>
    option.etaMinutes < bestOption.etaMinutes ? option : bestOption);
  if (!selectedRouteId || !routeOptions.some((route) => route.id === selectedRouteId)) {
    selectedRouteId = best.id;
  }
  const elapsed = performance.now() - started;
  document.getElementById("route-timing").textContent = `${elapsed.toFixed(2)} ms`;
  renderRouteOptions(best);
  renderRouteLine(destination);
  updateGoogleMapsLink(destination);
  if (lastBestRouteId && best.id !== lastBestRouteId) notifyRouteChange(best);
  lastBestRouteId = best.id;
  lastRouteRefresh = Date.now();
}

function renderRouteOptions(best) {
  const holder = document.getElementById("route-options");
  holder.replaceChildren();
  routeOptions.forEach((route) => {
    const button = document.createElement("button");
    button.type = "button";
    button.className = `route-option${route.id === selectedRouteId ? " selected" : ""}`;
    button.setAttribute("aria-pressed", String(route.id === selectedRouteId));
    button.addEventListener("click", () => {
      selectedRouteId = route.id;
      renderRouteOptions(best);
      renderRouteLine(DESTINATIONS[document.getElementById("destination").value]);
      updateGoogleMapsLink(DESTINATIONS[document.getElementById("destination").value]);
    });

    const name = document.createElement("span");
    name.className = "route-name";
    name.textContent = route.name;
    if (route.id === best.id) {
      const tag = document.createElement("span");
      tag.className = "best-tag";
      tag.textContent = "FASTEST";
      name.append(" ", tag);
    }

    const detail = document.createElement("span");
    detail.className = "route-detail";
    detail.textContent = `Simulated ${route.roads} · ${route.distance.toFixed(1)} km · ${route.trafficLabel}`;
    const time = document.createElement("span");
    time.className = "route-time";
    time.textContent = `${route.etaMinutes} min`;
    const timeHint = document.createElement("small");
    timeHint.textContent = route.id === best.id ? "best estimate" : "estimated";
    time.appendChild(timeHint);
    button.append(name, detail, time);
    holder.appendChild(button);
  });
}

function renderRouteLine(destination) {
  const holder = document.getElementById("route-layer");
  holder.replaceChildren();
  const start = project(position.lat, position.lng);
  const end = project(destination.lat, destination.lng);
  const variantIndex = Math.max(0, ROUTE_VARIANTS.findIndex((route) => route.id === selectedRouteId));
  const offset = (variantIndex - 1) * 22;
  const middle = {
    x: (start.x + end.x) / 2 - (end.y - start.y) * 0.08 + offset,
    y: (start.y + end.y) / 2 + (end.x - start.x) * 0.08 - offset
  };
  const points = `${start.x},${start.y} ${middle.x},${middle.y} ${end.x},${end.y}`;
  svgElement("polyline", { points, class: "route-shadow" }, holder);
  svgElement("polyline", { points, class: "route-line" }, holder);
  svgElement("circle", { cx: end.x, cy: end.y, r: 8, class: "route-destination" }, holder);
}

function updateGoogleMapsLink(destination) {
  const query = new URLSearchParams({
    api: "1",
    origin: `${position.lat},${position.lng}`,
    destination: `${destination.lat},${destination.lng}`,
    travelmode: "driving"
  });
  document.getElementById("google-maps-link").href =
    `https://www.google.com/maps/dir/?${query.toString()}`;
}

function renderTelemetry() {
  const point = project(position.lat, position.lng);
  document.getElementById("marker").setAttribute("transform", `translate(${point.x},${point.y})`);
  const insideMap = position.lat >= BOUNDS.minLat && position.lat <= BOUNDS.maxLat &&
    position.lng >= BOUNDS.minLng && position.lng <= BOUNDS.maxLng;
  if (realMode && !insideMap) {
    document.getElementById("location-note").textContent =
      "Your GPS is outside the Nairobi demo map. H3 indexing still works; the map stays focused on Nairobi.";
  }
  const trailNode = document.getElementById("trail");
  trailNode.setAttribute("class", "vehicle-trail");
  trailNode.setAttribute("points", trail.map((fix) => {
    const projected = project(fix.lat, fix.lng);
    return `${projected.x},${projected.y}`;
  }).join(" "));

  document.getElementById("stat-lat").textContent = position.lat.toFixed(5);
  document.getElementById("stat-lng").textContent = position.lng.toFixed(5);
  document.getElementById("stat-speed").textContent = `${(speedMps * 3.6).toFixed(1)} km/h${realMode ? "" : " (sim)"}`;
  document.getElementById("stat-accuracy").textContent = `${accuracyM.toFixed(0)} m`;
  if (h3) drawH3Cells();
  if (Date.now() - lastRouteRefresh >= ROUTE_REFRESH_MS) updateRouteOptions();
}

function simulatedStep() {
  const heading = Math.random() * Math.PI * 2;
  const distance = 0.00005 + Math.random() * 0.00009;
  position.lat += Math.cos(heading) * distance;
  position.lng += Math.sin(heading) * distance * 1.35;
  position.lat = Math.max(BOUNDS.minLat + 0.015, Math.min(BOUNDS.maxLat - 0.015, position.lat));
  position.lng = Math.max(BOUNDS.minLng + 0.015, Math.min(BOUNDS.maxLng - 0.015, position.lng));
  speedMps = 2 + Math.random() * 9;
  accuracyM = 5 + Math.random() * 22;
}

function tick() {
  if (!running || realMode) return;
  simulatedStep();
  lastFix = Date.now();
  updateCount++;
  trail.push({ lat: position.lat, lng: position.lng });
  if (trail.length > TRAIL_MAX) trail.shift();
  renderTelemetry();
}

function setRunning(next) {
  running = next;
  const button = document.getElementById("btn-pause");
  button.textContent = running ? "Ⅱ" : "▶";
  button.setAttribute("aria-label", running ? "Pause tracking" : "Resume tracking");
  button.classList.toggle("paused", !running);
  const pill = document.getElementById("mode-pill");
  pill.textContent = realMode ? (running ? "LIVE GPS" : "GPS PAUSED") : (running ? "SIMULATED GPS" : "SIM PAUSED");
  pill.classList.toggle("live", realMode && running);
}

function showToast(message) {
  const toast = document.getElementById("toast");
  toast.textContent = message;
  toast.classList.add("visible");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toast.classList.remove("visible"), 4500);
}

function notifyRouteChange(route) {
  if (!settings.alertsEnabled) return;
  const message = `${route.name} is now the fastest demo route at about ${route.etaMinutes} minutes.`;
  showToast(message);
  if ("Notification" in window && Notification.permission === "granted") {
    new Notification("Nairobi route update", { body: message });
  }
}

async function setAlertsEnabled(enabled) {
  settings.alertsEnabled = enabled;
  saveSettings();
  const note = document.getElementById("alert-note");
  if (!enabled) {
    note.textContent = "Alerts are off.";
    return;
  }
  if (!("Notification" in window)) {
    note.textContent = "In-app alerts are on. This browser does not support desktop notifications.";
    return;
  }
  if (Notification.permission === "default") {
    const permission = await Notification.requestPermission();
    note.textContent = permission === "granted"
      ? "In-app and browser alerts are on."
      : "In-app alerts are on; browser notification permission was not granted.";
    return;
  }
  note.textContent = Notification.permission === "granted"
    ? "In-app and browser alerts are on."
    : "In-app alerts are on; browser notifications are blocked.";
}

function enableRealLocation() {
  if (!navigator.geolocation) {
    document.getElementById("location-note").textContent =
      "This browser does not support geolocation. The Nairobi demo position is still active.";
    return;
  }
  navigator.geolocation.getCurrentPosition((fix) => {
    realMode = true;
    position = { lat: fix.coords.latitude, lng: fix.coords.longitude };
    accuracyM = fix.coords.accuracy || 20;
    speedMps = fix.coords.speed || 0;
    lastFix = Date.now();
    updateCount = 0;
    trail = [];
    document.getElementById("location-note").textContent =
      "Using your browser's real GPS. Location stays in this browser and is not sent to a server.";
    document.getElementById("btn-real").textContent = "Stop using GPS";
    setRunning(running);
    renderTelemetry();
    if (watchId === null) {
      watchId = navigator.geolocation.watchPosition((nextFix) => {
        if (!running) return;
        position = { lat: nextFix.coords.latitude, lng: nextFix.coords.longitude };
        accuracyM = nextFix.coords.accuracy || accuracyM;
        speedMps = nextFix.coords.speed || 0;
        lastFix = Date.now();
        updateCount++;
        trail.push({ lat: position.lat, lng: position.lng });
        if (trail.length > TRAIL_MAX) trail.shift();
        renderTelemetry();
      }, (error) => {
        document.getElementById("location-note").textContent =
          `GPS error (${error.code}): ${error.message}. Switched back to the Nairobi demo position.`;
        disableRealLocation();
      }, { enableHighAccuracy: true, maximumAge: 2000 });
    }
  }, (error) => {
    document.getElementById("location-note").textContent =
      `Could not get GPS (${error.message}). The Nairobi demo position is still active.`;
  }, { enableHighAccuracy: true, timeout: 10000 });
}

function disableRealLocation() {
  if (watchId !== null) {
    navigator.geolocation.clearWatch(watchId);
    watchId = null;
  }
  realMode = false;
  position = { lat: DESTINATIONS.cbd.lat, lng: DESTINATIONS.cbd.lng };
  speedMps = 0;
  accuracyM = 14;
  trail = [];
  document.getElementById("btn-real").textContent = "Use my GPS";
  document.getElementById("location-note").textContent =
    "Demo vehicle is back in Nairobi CBD. GPS is used only after you grant browser permission.";
  setRunning(running);
  lastRouteRefresh = 0;
  renderTelemetry();
}

function loadRating() {
  try {
    const saved = JSON.parse(localStorage.getItem(`${STORAGE_KEY}-rating`) || "null");
    if (!saved) return;
    selectedRating = saved.rating;
    updateRatingStars();
    document.getElementById("rating-note").value = saved.note || "";
    document.getElementById("rating-status").textContent =
      `Your ${saved.rating}-star rating is saved on this device.`;
  } catch (error) {
    console.warn("Saved rating could not be read:", error);
  }
}

function updateRatingStars() {
  document.querySelectorAll(".rating-stars button").forEach((button) => {
    const active = Number(button.dataset.rating) <= selectedRating;
    button.classList.toggle("active", active);
    button.setAttribute("aria-pressed", String(active && Number(button.dataset.rating) === selectedRating));
  });
}

function submitRating() {
  if (selectedRating < 1 || selectedRating > 5) {
    document.getElementById("rating-status").textContent = "Choose a star rating before submitting.";
    return;
  }
  const feedback = {
    rating: selectedRating,
    note: document.getElementById("rating-note").value.trim(),
    submittedAt: new Date().toISOString()
  };
  try {
    localStorage.setItem(`${STORAGE_KEY}-rating`, JSON.stringify(feedback));
    document.getElementById("rating-status").textContent =
      "Thanks — your rating is saved on this device only.";
  } catch (error) {
    console.error("Rating could not be saved:", error);
    document.getElementById("rating-status").textContent =
      "Rating could not be saved in this browser. Please check local storage settings.";
  }
}

function requestDemoSubscription(event) {
  event.preventDefault();
  const input = document.getElementById("mpesa-phone");
  const normalized = input.value.trim().replace(/[\s()-]/g, "");
  const international = normalized.startsWith("0")
    ? `+254${normalized.slice(1)}`
    : normalized.startsWith("254") ? `+${normalized}` : normalized;
  const status = document.getElementById("payment-status");
  if (!/^\+254[17]\d{8}$/.test(international)) {
    status.textContent = "Enter a valid Kenyan M-Pesa number, such as 0712 345 678.";
    input.focus();
    return;
  }
  status.textContent =
    "Demo only: no STK push was sent and no payment was taken. Configure Safaricom Daraja sandbox on a secure backend to enable M-Pesa.";
}

async function init() {
  buildMap();
  document.getElementById("btn-pause").addEventListener("click", () => setRunning(!running));
  document.getElementById("btn-real").addEventListener("click", () => {
    if (realMode) disableRealLocation();
    else enableRealLocation();
  });
  document.getElementById("btn-sim").addEventListener("click", disableRealLocation);
  document.getElementById("destination").addEventListener("change", () => {
    selectedRouteId = null;
    updateRouteOptions();
  });
  document.getElementById("alerts-toggle").checked = settings.alertsEnabled;
  document.getElementById("alerts-toggle").addEventListener("change", (event) => {
    setAlertsEnabled(event.target.checked);
  });
  document.querySelectorAll(".rating-stars button").forEach((button) => {
    button.addEventListener("click", () => {
      selectedRating = Number(button.dataset.rating);
      updateRatingStars();
    });
  });
  document.getElementById("rating-submit").addEventListener("click", submitRating);
  document.getElementById("subscription-form").addEventListener("submit", requestDemoSubscription);
  loadRating();

  try {
    const response = await fetch("/api/landmarks");
    if (!response.ok) throw new Error(`Landmark request failed with HTTP ${response.status}`);
    landmarks = await response.json();
    buildLandmarks();
  } catch (error) {
    console.error("Nairobi landmark data could not be loaded:", error);
    document.getElementById("h3-status").textContent = "Map data unavailable";
  }

  try {
    h3 = await import("https://cdn.jsdelivr.net/npm/h3-js@4.2.1/+esm");
    document.getElementById("h3-status").textContent = `H3 resolution ${H3_RESOLUTION} · k-ring 1`;
  } catch (error) {
    console.error("H3 library could not be loaded:", error);
    document.getElementById("h3-status").textContent = "H3 unavailable · check network";
    document.getElementById("stat-cell").textContent = "H3 library unavailable";
  }

  setRunning(true);
  updateRouteOptions();
  renderTelemetry();
  document.getElementById("alert-note").textContent = settings.alertsEnabled
    ? "In-app route alerts are on."
    : "Alerts are off.";
  setInterval(tick, UPDATE_MS);
}

init();
