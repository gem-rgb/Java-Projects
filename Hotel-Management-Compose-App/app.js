/* Imena Hotel Manager — web prototype.
 * Ports the domain rules from the Android/Compose app (HotelRules.kt,
 * HotelRepository.kt, HotelEntities.kt) to browser JavaScript.
 * All records persist in localStorage; room catalog is seeded from /api/rooms.
 */
"use strict";

const LS_KEY = "imena-hotel-web-v1";
const RES = {
  CONFIRMED: "Confirmed",
  CHECKED_IN: "Checked in",
  CHECKED_OUT: "Checked out",
  CANCELLED: "Cancelled"
};
const COND = { READY: "Ready", NEEDS_CLEANING: "Needs cleaning", MAINTENANCE: "Maintenance" };
const PAY = {
  UNPAID: "Unpaid", PART_PAID: "Part paid", PAID: "Paid"
};
const METHOD = {
  MANUAL: "Manual / cash",
  MPESA: "Safaricom M-PESA",
  AIRTEL: "Airtel Money",
  BANK: "Bank transfer"
};
const TASK = { OPEN: "Open", IN_PROGRESS: "In progress", DONE: "Done" };
const SENT = { POSITIVE: "Positive", MIXED: "Mixed", NEGATIVE: "Needs attention" };

let state = null;
let helpers = [];
let selectedRoom = null;
let openReservationId = null;
let openReviewReservationId = null;

/* ---------- persistence ---------- */
function loadState() {
  try {
    const raw = localStorage.getItem(LS_KEY);
    if (raw) return JSON.parse(raw);
  } catch (e) { /* fall through */ }
  return { rooms: [], reservations: [], invoices: [], tasks: [], reviews: [] };
}
function saveState() { localStorage.setItem(LS_KEY, JSON.stringify(state)); }

function uid() {
  return "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx".replace(/[xy]/g, c => {
    const r = Math.random() * 16 | 0;
    return (c === "x" ? r : (r & 0x3 | 0x8)).toString(16);
  });
}

/* ---------- date helpers ---------- */
function todayStr() {
  const d = new Date();
  return d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0") + "-" + String(d.getDate()).padStart(2, "0");
}
function addDays(dateStr, n) {
  const d = new Date(dateStr + "T00:00:00");
  d.setDate(d.getDate() + n);
  return d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0") + "-" + String(d.getDate()).padStart(2, "0");
}
function parseDate(s) { return new Date(s + "T00:00:00"); }
function daysBetween(a, b) { return Math.round((parseDate(b) - parseDate(a)) / 86400000); }
function overlaps(aIn, aOut, bIn, bOut) { return aIn < bOut && aOut > bIn; }
function fmtKes(n) { return "KES " + Number(n).toLocaleString("en-KE"); }
function fmtDate(s) {
  const d = parseDate(s);
  return d.toLocaleDateString("en-KE", { day: "numeric", month: "short", year: "numeric" });
}
function esc(s) {
  return String(s).replace(/[&<>"']/g, c =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

/* ---------- domain rules (ported from HotelRules.kt) ---------- */
function validateReservation(name, email, phone, checkIn, checkOut, guests) {
  if (name.trim().length < 2) return "Enter the guest's full name.";
  if (name.trim().length > 100) return "Guest names must be 100 characters or fewer.";
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) return "Enter a valid email address.";
  const digits = (phone.match(/\d/g) || []).length;
  if (!/^\+?[0-9 ()-]+$/.test(phone.trim()) || digits < 9 || digits > 15)
    return "Enter a valid phone number with 9 to 15 digits.";
  if (!/^\d{4}-\d{2}-\d{2}$/.test(checkIn) || isNaN(parseDate(checkIn)))
    return "Choose a valid check-in date (YYYY-MM-DD).";
  if (!/^\d{4}-\d{2}-\d{2}$/.test(checkOut) || isNaN(parseDate(checkOut)))
    return "Choose a valid check-out date (YYYY-MM-DD).";
  if (checkIn < todayStr()) return "Check-in cannot be in the past.";
  if (!(checkOut > checkIn)) return "Check-out must be after check-in.";
  if (daysBetween(checkIn, checkOut) > 60) return "A reservation can be up to 60 nights.";
  const g = parseInt(guests, 10);
  if (isNaN(g)) return "Enter the number of guests.";
  if (g < 1 || g > 12) return "Guest count must be between 1 and 12.";
  return null;
}

function reservationTotal(res) {
  const nights = Math.max(0, daysBetween(res.checkInDate, res.checkOutDate));
  return res.nightlyRateKes * nights;
}

function availableRooms(checkIn, checkOut, guestCount, category, roomNo, amenity) {
  return state.rooms.filter(room => {
    if (room.condition !== COND.READY) return false;
    if (room.capacity < guestCount) return false;
    if (category && room.category !== category) return false;
    if (roomNo && !room.roomNumber.toLowerCase().includes(roomNo.toLowerCase())) return false;
    if (amenity && !room.amenities.toLowerCase().includes(amenity.toLowerCase())) return false;
    return !state.reservations.some(res =>
      res.roomId === room.id && res.status !== RES.CANCELLED &&
      overlaps(checkIn, checkOut, res.checkInDate, res.checkOutDate));
  });
}

/* SmartRoomPricing.rateKes */
function rateKes(baseRate, dateStr, occupancyRatio, daysUntilArrival) {
  const dow = parseDate(dateStr).getDay(); // 5=Fri, 6=Sat
  const occupancyFactor = occupancyRatio >= 0.9 ? 1.25 : occupancyRatio >= 0.7 ? 1.12
    : occupancyRatio < 0.3 ? 0.9 : 1.0;
  const weekendFactor = (dow === 5 || dow === 6) ? 1.08 : 1.0;
  const advanceFactor = daysUntilArrival >= 30 ? 0.95 : 1.0;
  let adjusted = baseRate * occupancyFactor * weekendFactor * advanceFactor;
  adjusted = Math.min(Math.max(adjusted, baseRate * 0.8), baseRate * 1.5);
  return Math.round(adjusted / 100) * 100;
}

function currentOccupancyRatio() {
  const today = todayStr(), end = addDays(today, 30);
  const capacity = state.rooms.filter(r => r.condition !== COND.MAINTENANCE).length * 30;
  if (!capacity) return 0;
  let occupied = 0;
  for (const res of state.reservations) {
    if (res.status === RES.CANCELLED) continue;
    const start = res.checkInDate > today ? res.checkInDate : today;
    const finish = res.checkOutDate < end ? res.checkOutDate : end;
    if (finish > start) occupied += daysBetween(start, finish);
  }
  return Math.min(1, occupied / capacity);
}

/* BookingPredictions.nextThirtyDays */
function bookingForecast() {
  const today = todayStr(), end = addDays(today, 30);
  const capacity = state.rooms.filter(r => r.condition !== COND.MAINTENANCE).length * 30;
  let occupied = 0;
  for (const res of state.reservations) {
    if (res.status === RES.CANCELLED) continue;
    const start = res.checkInDate > today ? res.checkInDate : today;
    const finish = res.checkOutDate < end ? res.checkOutDate : end;
    if (finish > start) occupied += daysBetween(start, finish);
  }
  occupied = Math.min(occupied, capacity);
  const ratio = capacity === 0 ? 0 : Math.floor(occupied * 100 / capacity);
  const expectedRatio = Math.min(95, ratio + 15);
  const expectedBooked = Math.floor(state.rooms.length * expectedRatio / 100);
  const active = state.reservations.filter(r =>
    r.status !== RES.CANCELLED && r.checkOutDate > today).length;
  return {
    occupiedRoomNights: occupied,
    availableRoomNights: capacity,
    occupancyPercent: expectedRatio,
    bookedReservations: Math.max(active, expectedBooked)
  };
}

/* ReviewSentimentAnalyzer.analyze */
const POS_WORDS = new Set(["amazing","clean","comfortable","excellent","friendly","great","helpful",
  "love","lovely","perfect","recommend","relaxing","wonderful","good","nzuri","safi","asante","poa"]);
const NEG_WORDS = new Set(["bad","broken","dirty","disappointed","expensive","late","noisy","poor",
  "rude","slow","uncomfortable","worst","issue","problem","not","mbaya","chafu","kechlewa"]);
function analyzeSentiment(comment, rating) {
  const words = comment.toLowerCase().split(/[^\p{L}]+/u).filter(Boolean);
  const score = words.filter(w => POS_WORDS.has(w)).length - words.filter(w => NEG_WORDS.has(w)).length;
  if (rating <= 2 || score <= -2) return SENT.NEGATIVE;
  if (rating >= 4 && score >= 0) return SENT.POSITIVE;
  return SENT.MIXED;
}

/* ---------- UI helpers ---------- */
function toast(msg) {
  const t = document.getElementById("toast");
  t.textContent = msg;
  t.classList.remove("hidden");
  clearTimeout(toast._t);
  toast._t = setTimeout(() => t.classList.add("hidden"), 2600);
}
function condTag(c) {
  const cls = c === COND.READY ? "ready" : c === COND.NEEDS_CLEANING ? "needs" : "maint";
  return `<span class="tag ${cls}">${esc(c)}</span>`;
}
function statusTag(s) {
  const cls = s === RES.CONFIRMED ? "conf" : s === RES.CHECKED_IN ? "cin"
    : s === RES.CHECKED_OUT ? "cout" : "can";
  return `<span class="tag ${cls}">${esc(s)}</span>`;
}
function payTag(s) {
  const cls = s === PAY.PAID ? "pos" : s === PAY.PART_PAID ? "mix" : "neg";
  return `<span class="tag ${cls}">${esc(s)}</span>`;
}
function findInvoice(reservationId) {
  return state.invoices.find(i => i.reservationId === reservationId);
}
function findRoom(id) { return state.rooms.find(r => r.id === id); }

/* ---------- search & booking ---------- */
function renderSearchResults(rooms, recommended = false) {
  const el = document.getElementById("searchResults");
  if (!rooms.length) {
    el.innerHTML = `<div class="card"><p class="muted">No rooms match those filters.</p></div>`;
    return;
  }
  el.innerHTML = rooms.map((r, idx) => `
    <div class="room-card">
      <div class="res-head"><h3>${esc(r.name)}</h3>${condTag(r.condition)}</div>
      <span class="room-no">Room ${esc(r.roomNumber)} · ${esc(r.category)} · sleeps ${r.capacity}</span>
      <span class="muted">${esc(r.amenities)}</span>
      <span><strong>${fmtKes(r.nightlyRateKes)}</strong> / night (base)</span>
      <div class="row" style="margin-top:8px">
        <button class="btn small" data-book="${idx}">Book</button>
        ${recommended && idx === 0 ? `<span class="tag conf">Recommended</span>` : ""}
      </div>
    </div>`).join("");
  el.querySelectorAll("[data-book]").forEach(btn => {
    btn.addEventListener("click", () => openBook(rooms[+btn.dataset.book]));
  });
}

function openBook(room) {
  selectedRoom = room;
  document.getElementById("bookRoomLabel").textContent =
    `— Room ${room.roomNumber}, ${room.name} (${fmtKes(room.nightlyRateKes)}/night)`;
  document.getElementById("bookPanel").classList.remove("hidden");
  document.getElementById("bookError").textContent = "";
  const ci = document.getElementById("sCheckIn").value;
  const co = document.getElementById("sCheckOut").value;
  document.getElementById("bGuests").value = document.getElementById("sGuests").value || 1;
  if (ci) document.getElementById("sCheckIn").value = ci;
  if (co) document.getElementById("sCheckOut").value = co;
  document.getElementById("bookPanel").scrollIntoView({ behavior: "smooth" });
}

function doSearch() {
  const checkIn = document.getElementById("sCheckIn").value;
  const checkOut = document.getElementById("sCheckOut").value;
  const guests = parseInt(document.getElementById("sGuests").value || "1", 10);
  const category = document.getElementById("sCategory").value;
  const roomNo = document.getElementById("sRoom").value.trim();
  const amenity = document.getElementById("sAmenity").value.trim();
  if (!checkIn || !checkOut || checkIn >= checkOut) {
    toast("Choose valid check-in and check-out dates first.");
    return;
  }
  const rooms = availableRooms(checkIn, checkOut, guests, category, roomNo, amenity);
  renderSearchResults(rooms);
}

function doRecommend() {
  const checkIn = document.getElementById("sCheckIn").value;
  const checkOut = document.getElementById("sCheckOut").value;
  const guests = parseInt(document.getElementById("sGuests").value || "1", 10);
  const category = document.getElementById("sCategory").value;
  const roomNo = document.getElementById("sRoom").value.trim();
  const amenity = document.getElementById("sAmenity").value.trim();
  if (!checkIn || !checkOut || checkIn >= checkOut) {
    toast("Choose valid check-in and check-out dates first.");
    return;
  }
  const occ = currentOccupancyRatio();
  const rooms = availableRooms(checkIn, checkOut, guests, category, roomNo, amenity)
    .map(r => ({ ...r, estRate: rateKes(r.nightlyRateKes, checkIn, occ, daysBetween(todayStr(), checkIn)) }));
  rooms.sort((a, b) => (a.estRate - b.estRate) || (a.nightlyRateKes - b.nightlyRateKes));
  renderSearchResults(rooms, true);
  if (rooms.length) {
    document.getElementById("searchResults").insertAdjacentHTML("afterbegin",
      `<p class="muted" style="grid-column:1/-1">Recommendation: ready room with enough capacity and the lowest estimated rate for ${fmtDate(checkIn)} → ${fmtDate(checkOut)}.</p>`);
  }
}

function confirmBooking() {
  const err = document.getElementById("bookError");
  err.textContent = "";
  if (!selectedRoom) return;
  const name = document.getElementById("bName").value;
  const email = document.getElementById("bEmail").value;
  const phone = document.getElementById("bPhone").value;
  const guests = document.getElementById("bGuests").value;
  const checkIn = document.getElementById("sCheckIn").value;
  const checkOut = document.getElementById("sCheckOut").value;
  const problem = validateReservation(name, email, phone, checkIn, checkOut, guests);
  if (problem) { err.textContent = problem; return; }
  const guestCount = parseInt(guests, 10);
  if (selectedRoom.capacity < guestCount) {
    err.textContent = `This room accommodates up to ${selectedRoom.capacity} guests.`;
    return;
  }
  const conflict = state.reservations.some(r =>
    r.roomId === selectedRoom.id && r.status !== RES.CANCELLED &&
    overlaps(checkIn, checkOut, r.checkInDate, r.checkOutDate));
  if (conflict) { err.textContent = "This room was just booked for those dates."; return; }

  const occ = currentOccupancyRatio();
  const rate = rateKes(selectedRoom.nightlyRateKes, checkIn, occ, daysBetween(todayStr(), checkIn));
  const id = uid();
  const now = Date.now();
  const reservation = {
    id, guestName: name.trim(), guestEmail: email.trim(), guestPhone: phone.trim(),
    roomId: selectedRoom.id, roomNumber: selectedRoom.roomNumber,
    roomName: selectedRoom.name, checkInDate: checkIn, checkOutDate: checkOut,
    guestCount, nightlyRateKes: rate, status: RES.CONFIRMED,
    checkedInAt: null, checkedOutAt: null, createdAt: now
  };
  const invoice = {
    id: uid(), reservationId: id,
    invoiceNumber: "IMN-" + new Date().getFullYear() + "-" + uid().slice(0, 6).toUpperCase(),
    amountKes: reservationTotal(reservation), paidAmountKes: 0,
    paymentStatus: PAY.UNPAID, paymentMethod: METHOD.MANUAL,
    transactionReference: "", updatedAt: now
  };
  state.reservations.push(reservation);
  state.invoices.push(invoice);
  saveState();
  toast(`Booked room ${reservation.roomNumber} — ${fmtKes(rate)}/night.`);
  document.getElementById("bookPanel").classList.add("hidden");
  selectedRoom = null;
  doSearch();
  renderBookings();
}

/* ---------- bookings / check-in-out ---------- */
function renderBookings() {
  const q = document.getElementById("rSearch").value.trim().toLowerCase();
  const st = document.getElementById("rStatus").value;
  const list = document.getElementById("reservationList");
  const filtered = state.reservations.filter(r => {
    if (st && r.status !== st) return false;
    if (!q) return true;
    return (r.guestName + " " + r.roomNumber + " " + r.roomName + " " + r.status)
      .toLowerCase().includes(q);
  }).sort((a, b) => b.createdAt - a.createdAt);
  if (!filtered.length) {
    list.innerHTML = `<div class="card"><p class="muted">No reservations yet. Use Room search to create one.</p></div>`;
    return;
  }
  list.innerHTML = filtered.map(r => {
    const inv = findInvoice(r.id);
    return `<div class="res-card">
      <div class="res-head">
        <strong>${esc(r.guestName)}</strong>${statusTag(r.status)}
      </div>
      <div class="res-meta">
        Room ${esc(r.roomNumber)} — ${esc(r.roomName)} · ${fmtDate(r.checkInDate)} → ${fmtDate(r.checkOutDate)}
        · ${r.guestCount} guest(s) · ${fmtKes(r.nightlyRateKes)}/night · total ${fmtKes(reservationTotal(r))}
        ${inv ? `· invoice ${esc(inv.invoiceNumber)} ${payTag(inv.paymentStatus)}` : ""}
      </div>
      <div class="res-actions">
        ${r.status === RES.CONFIRMED ? `<button class="btn small" data-checkin="${r.id}">Check in</button>
          <button class="btn small danger" data-cancel="${r.id}">Cancel</button>` : ""}
        ${r.status === RES.CHECKED_IN ? `<button class="btn small" data-checkout="${r.id}">Check out</button>` : ""}
        ${r.status !== RES.CANCELLED ? `<button class="btn small secondary" data-invoice="${r.id}">Invoice &amp; payment</button>` : ""}
        ${r.status === RES.CHECKED_OUT ? `<button class="btn small secondary" data-review="${r.id}">Add review</button>` : ""}
      </div>
    </div>`;
  }).join("");
  list.querySelectorAll("[data-checkin]").forEach(b => b.addEventListener("click", () => setStatus(b.dataset.checkin, RES.CHECKED_IN)));
  list.querySelectorAll("[data-checkout]").forEach(b => b.addEventListener("click", () => setStatus(b.dataset.checkout, RES.CHECKED_OUT)));
  list.querySelectorAll("[data-cancel]").forEach(b => b.addEventListener("click", () => setStatus(b.dataset.cancel, RES.CANCELLED)));
  list.querySelectorAll("[data-invoice]").forEach(b => b.addEventListener("click", () => openInvoice(b.dataset.invoice)));
  list.querySelectorAll("[data-review]").forEach(b => b.addEventListener("click", () => openReview(b.dataset.review)));
}

function setStatus(id, status) {
  const res = state.reservations.find(r => r.id === id);
  if (!res) return;
  const now = Date.now();
  if (status === RES.CHECKED_IN) {
    if (res.status !== RES.CONFIRMED) { toast("Only a confirmed reservation can be checked in."); return; }
    res.checkedInAt = now;
  } else if (status === RES.CHECKED_OUT) {
    if (res.status !== RES.CHECKED_IN) { toast("Only an active stay can be checked out."); return; }
    res.checkedOutAt = now;
    // checkout queues housekeeping + marks room
    const room = findRoom(res.roomId);
    if (room) {
      state.tasks.push({
        id: uid(), roomId: room.id, roomNumber: room.roomNumber,
        taskType: "Housekeeping",
        notes: "Turnover clean after " + res.guestName + "'s stay.",
        status: TASK.OPEN, createdAt: now
      });
      room.condition = COND.NEEDS_CLEANING;
    }
  } else if (status === RES.CANCELLED) {
    if (res.status !== RES.CONFIRMED) { toast("An active or completed stay cannot be cancelled here."); return; }
  }
  res.status = status;
  saveState();
  renderBookings(); renderOps();
  toast("Reservation " + status.toLowerCase() + ".");
}

/* ---------- invoices & payments ---------- */
function openInvoice(reservationId) {
  openReservationId = reservationId;
  const res = state.reservations.find(r => r.id === reservationId);
  const inv = findInvoice(reservationId);
  const panel = document.getElementById("invoicePanel");
  if (!res || !inv) return;
  const balance = inv.amountKes - inv.paidAmountKes;
  panel.classList.remove("hidden");
  panel.innerHTML = `
    <h2>Invoice ${esc(inv.invoiceNumber)}</h2>
    <p class="muted">${esc(res.guestName)} · room ${esc(res.roomNumber)} · ${fmtDate(res.checkInDate)} → ${fmtDate(res.checkOutDate)}</p>
    <table class="invoice-table">
      <tr><th>Room nights</th><th>Amount</th><th>Paid</th><th>Balance</th><th>Status</th></tr>
      <tr>
        <td>${daysBetween(res.checkInDate, res.checkOutDate)} × ${fmtKes(res.nightlyRateKes)}</td>
        <td>${fmtKes(inv.amountKes)}</td>
        <td>${fmtKes(inv.paidAmountKes)}</td>
        <td>${fmtKes(balance)}</td>
        <td>${payTag(inv.paymentStatus)}</td>
      </tr>
    </table>
    <p class="muted">Method: ${esc(inv.paymentMethod)}${inv.transactionReference ? " · Ref: " + esc(inv.transactionReference) : ""}</p>
    <div class="pay-row">
      <label>Amount (KES) <input type="number" id="payAmount" min="1" max="${balance}" value="${balance}"></label>
      <label>Method
        <select id="payMethod">
          <option>${METHOD.MANUAL}</option><option>${METHOD.BANK}</option>
          <option>${METHOD.MPESA}</option><option>${METHOD.AIRTEL}</option>
        </select>
      </label>
      <label>Reference <input type="text" id="payRef" maxlength="60" placeholder="Provider txn ref"></label>
      <button class="btn" id="payBtn">Record payment</button>
    </div>
    <div id="payError" class="error"></div>
    <div class="row"><button class="btn ghost small" id="shareInv">Share invoice summary</button></div>`;
  document.getElementById("payBtn").addEventListener("click", recordPayment);
  document.getElementById("shareInv").addEventListener("click", () => {
    const text = `Invoice ${inv.invoiceNumber}: ${res.guestName}, room ${res.roomNumber}, ` +
      `${fmtDate(res.checkInDate)} to ${fmtDate(res.checkOutDate)}, total ${fmtKes(inv.amountKes)}, ` +
      `paid ${fmtKes(inv.paidAmountKes)}, balance ${fmtKes(balance)} (${inv.paymentStatus}).`;
    if (navigator.share) navigator.share({ title: "Hotel invoice", text }).catch(() => {});
    else { navigator.clipboard?.writeText(text); toast("Invoice summary copied to clipboard."); }
  });
  panel.scrollIntoView({ behavior: "smooth" });
}

function recordPayment() {
  const res = state.reservations.find(r => r.id === openReservationId);
  const inv = findInvoice(openReservationId);
  const err = document.getElementById("payError");
  if (!res || !inv) return;
  err.textContent = "";
  const amount = parseInt(document.getElementById("payAmount").value, 10);
  const method = document.getElementById("payMethod").value;
  const ref = document.getElementById("payRef").value.trim();
  const balance = inv.amountKes - inv.paidAmountKes;
  if (!amount || amount <= 0) { err.textContent = "Payment amount must be greater than zero."; return; }
  if (amount > balance) { err.textContent = "Payment exceeds the remaining invoice balance."; return; }
  if ((method === METHOD.MPESA || method === METHOD.AIRTEL) && !ref) {
    err.textContent = "Enter the provider transaction reference after confirming payment."; return;
  }
  if (ref.length > 60) { err.textContent = "Payment reference must be 60 characters or fewer."; return; }
  const paid = inv.paidAmountKes + amount;
  inv.paidAmountKes = paid;
  inv.paymentStatus = paid >= inv.amountKes ? PAY.PAID : paid > 0 ? PAY.PART_PAID : PAY.UNPAID;
  inv.paymentMethod = method;
  const combined = [inv.transactionReference, ref].filter(Boolean).join(", ").slice(0, 200);
  inv.transactionReference = combined;
  inv.updatedAt = Date.now();
  saveState();
  openInvoice(openReservationId);
  renderBookings();
  toast("Payment recorded.");
}

/* ---------- operations: tasks & room board ---------- */
function renderOps() {
  const tRoom = document.getElementById("tRoom");
  tRoom.innerHTML = state.rooms.map(r =>
    `<option value="${r.id}">Room ${esc(r.roomNumber)} — ${esc(r.name)}</option>`).join("");
  const pRoom = document.getElementById("pRoom");
  pRoom.innerHTML = state.rooms.map(r =>
    `<option value="${r.id}">Room ${esc(r.roomNumber)} — ${esc(r.name)} (${fmtKes(r.nightlyRateKes)})</option>`).join("");

  const list = document.getElementById("taskList");
  if (!state.tasks.length) {
    list.innerHTML = `<div class="card"><p class="muted">No housekeeping or maintenance tasks.</p></div>`;
  } else {
    list.innerHTML = state.tasks.slice().sort((a, b) => b.createdAt - a.createdAt).map(t => `
      <div class="task-item">
        <div class="info">
          <strong>Room ${esc(t.roomNumber)}</strong> · ${esc(t.taskType)} · ${esc(t.notes || "")}
          <br><small>${new Date(t.createdAt).toLocaleString()}</small>
        </div>
        <select class="status-sel" data-task="${t.id}">
          <option ${t.status === TASK.OPEN ? "selected" : ""}>${TASK.OPEN}</option>
          <option ${t.status === TASK.IN_PROGRESS ? "selected" : ""}>${TASK.IN_PROGRESS}</option>
          <option ${t.status === TASK.DONE ? "selected" : ""}>${TASK.DONE}</option>
        </select>
      </div>`).join("");
    list.querySelectorAll("[data-task]").forEach(sel =>
      sel.addEventListener("change", () => updateTask(sel.dataset.task, sel.value)));
  }

  document.getElementById("roomBoard").innerHTML = state.rooms.map(r => `
    <div class="room-card">
      <div class="res-head"><h3>Room ${esc(r.roomNumber)}</h3>${condTag(r.condition)}</div>
      <span class="room-no">${esc(r.name)} · ${esc(r.category)} · sleeps ${r.capacity}</span>
      <span class="muted">${esc(r.amenities)}</span>
      <span><strong>${fmtKes(r.nightlyRateKes)}</strong> / night</span>
    </div>`).join("");
}

function addTask() {
  const err = document.getElementById("taskError");
  err.textContent = "";
  const room = findRoom(parseInt(document.getElementById("tRoom").value, 10));
  const type = document.getElementById("tType").value;
  const notes = document.getElementById("tNotes").value.trim();
  if (!room) return;
  if (type !== "Housekeeping" && type !== "Maintenance") {
    err.textContent = "Choose housekeeping or maintenance."; return;
  }
  if (notes.length > 240) { err.textContent = "Task notes must be 240 characters or fewer."; return; }
  state.tasks.push({
    id: uid(), roomId: room.id, roomNumber: room.roomNumber,
    taskType: type, notes, status: TASK.OPEN, createdAt: Date.now()
  });
  room.condition = type === "Maintenance" ? COND.MAINTENANCE : COND.NEEDS_CLEANING;
  saveState();
  document.getElementById("tNotes").value = "";
  renderOps(); doSearch();
  toast("Task opened for room " + room.roomNumber + ".");
}

function updateTask(id, status) {
  if (![TASK.OPEN, TASK.IN_PROGRESS, TASK.DONE].includes(status)) return;
  const task = state.tasks.find(t => t.id === id);
  if (!task) return;
  task.status = status;
  if (status === TASK.DONE) {
    const room = findRoom(task.roomId);
    if (room) {
      const unfinished = state.tasks.filter(t => t.roomId === room.id && t.status !== TASK.DONE);
      if (unfinished.length === 0) room.condition = COND.READY;
      else if (unfinished.some(t => t.taskType === "Maintenance")) room.condition = COND.MAINTENANCE;
      else room.condition = COND.NEEDS_CLEANING;
    }
  }
  saveState();
  renderOps(); doSearch();
}

/* ---------- pricing ---------- */
function calcPricing() {
  const room = findRoom(parseInt(document.getElementById("pRoom").value, 10));
  const date = document.getElementById("pDate").value;
  const occ = parseFloat(document.getElementById("pOcc").value);
  const out = document.getElementById("pResult");
  if (!room || !date || isNaN(occ)) { out.innerHTML = `<p class="error">Choose a room, date, and occupancy.</p>`; return; }
  const daysUntil = daysBetween(todayStr(), date);
  const rate = rateKes(room.nightlyRateKes, date, Math.min(1, Math.max(0, occ)), daysUntil);
  const dow = parseDate(date).getDay();
  out.innerHTML = `
    <div class="summary-cards">
      <div class="card"><div class="num">${fmtKes(rate)}</div><div class="muted">Estimated rate / night</div></div>
      <div class="card"><div class="num">${fmtKes(room.nightlyRateKes)}</div><div class="muted">Base rate</div></div>
      <div class="card"><div class="num">${dow === 5 || dow === 6 ? "Weekend" : "Weekday"}</div><div class="muted">${fmtDate(date)}</div></div>
      <div class="card"><div class="num">${Math.max(0, daysUntil)}d</div><div class="muted">Lead time</div></div>
    </div>`;
}

/* ---------- outlook ---------- */
function renderOutlook() {
  const f = bookingForecast();
  document.getElementById("outlookSummary").innerHTML = `
    <div class="summary-cards">
      <div class="card"><div class="num">${f.occupancyPercent}%</div><div class="muted">Expected occupancy</div></div>
      <div class="card"><div class="num">${f.occupiedRoomNights}</div><div class="muted">Occupied room-nights (30d)</div></div>
      <div class="card"><div class="num">${f.availableRoomNights}</div><div class="muted">Available room-nights</div></div>
      <div class="card"><div class="num">${f.bookedReservations}</div><div class="muted">Expected active bookings</div></div>
    </div>`;
  // daily bars: booked room-nights per day
  const today = todayStr();
  const bars = [];
  for (let i = 0; i < 30; i++) {
    const d = addDays(today, i);
    let count = 0;
    for (const res of state.reservations) {
      if (res.status === RES.CANCELLED) continue;
      if (d >= res.checkInDate && d < res.checkOutDate) count++;
    }
    bars.push({ d, count });
  }
  const max = Math.max(1, ...bars.map(b => b.count));
  document.getElementById("outlookBars").innerHTML = bars.map(b => `
    <div class="bar" title="${fmtDate(b.d)}: ${b.count} room(s) booked">
      <div class="fill" style="height:${Math.round(b.count / max * 110)}px"></div>
      <div class="lbl">${b.d.slice(5)}</div>
    </div>`).join("");
}

/* ---------- helper ---------- */
function helperReply(question) {
  const q = question.trim().toLowerCase();
  if (!q) return "Ask me about rooms, check-in, checkout, invoices, or payments.";
  for (const h of helpers) {
    if (h.keywords.some(k => q.includes(k))) return h.answer;
  }
  return "I can help with room availability, recommendations, reservation check-in/out, invoices, payment methods, housekeeping, room pricing, and guest reviews.";
}
function askHelper() {
  const input = document.getElementById("hQuestion");
  const q = input.value.trim();
  if (!q) return;
  const log = document.getElementById("hLog");
  log.insertAdjacentHTML("beforeend",
    `<div class="msg q">${esc(q)}</div><div class="msg a">${esc(helperReply(q))}</div>`);
  input.value = "";
  log.scrollTop = log.scrollHeight;
}

/* ---------- reviews & insights ---------- */
function openReview(reservationId) {
  openReviewReservationId = reservationId;
  const res = state.reservations.find(r => r.id === reservationId);
  const panel = document.getElementById("reviewPanel");
  if (!res) return;
  panel.classList.remove("hidden");
  panel.innerHTML = `
    <h2>Guest review — ${esc(res.guestName)}</h2>
    <p class="muted">Room ${esc(res.roomNumber)} · stay ${fmtDate(res.checkInDate)} → ${fmtDate(res.checkOutDate)}</p>
    <div class="row" style="align-items:center">
      <label>Rating
        <select id="revRating">${[5,4,3,2,1].map(n => `<option value="${n}">${n} ★</option>`).join("")}</select>
      </label>
    </div>
    <label style="margin-top:10px">Comment <textarea id="revComment" rows="3" maxlength="1000" placeholder="5 to 1,000 characters"></textarea></label>
    <div id="revError" class="error"></div>
    <div class="row"><button class="btn" id="revSave">Save review</button></div>`;
  document.getElementById("revSave").addEventListener("click", () => {
    const rating = parseInt(document.getElementById("revRating").value, 10);
    const comment = document.getElementById("revComment").value.trim();
    const err = document.getElementById("revError");
    if (comment.length < 5 || comment.length > 1000) {
      err.textContent = "Review comments must be 5 to 1,000 characters."; return;
    }
    if (state.reviews.some(r => r.reservationId === reservationId)) {
      err.textContent = "This reservation already has a review."; return;
    }
    state.reviews.push({
      id: uid(), reservationId, guestName: res.guestName,
      comment, rating, sentiment: analyzeSentiment(comment, rating),
      createdAt: Date.now()
    });
    saveState();
    panel.classList.add("hidden");
    renderInsights();
    toast("Review saved.");
  });
  panel.scrollIntoView({ behavior: "smooth" });
}

function renderInsights() {
  const counts = { [SENT.POSITIVE]: 0, [SENT.MIXED]: 0, [SENT.NEGATIVE]: 0 };
  state.reviews.forEach(r => { if (counts[r.sentiment] !== undefined) counts[r.sentiment]++; });
  document.getElementById("sentimentCounts").innerHTML = `
    <div class="sentiment-row">
      <div class="card"><div class="num" style="color:var(--accent-2)">${counts[SENT.POSITIVE]}</div><div class="muted">${SENT.POSITIVE}</div></div>
      <div class="card"><div class="num" style="color:var(--warn)">${counts[SENT.MIXED]}</div><div class="muted">${SENT.MIXED}</div></div>
      <div class="card"><div class="num" style="color:var(--danger)">${counts[SENT.NEGATIVE]}</div><div class="muted">${SENT.NEGATIVE}</div></div>
      <div class="card"><div class="num">${state.reviews.length}</div><div class="muted">Total reviews</div></div>
    </div>`;
  document.getElementById("reviewList").innerHTML = state.reviews.length ?
    state.reviews.slice().sort((a, b) => b.createdAt - a.createdAt).map(r => `
      <div class="review-item">
        <div class="res-head"><strong>${esc(r.guestName)}</strong><span class="stars">${"★".repeat(r.rating)}${"☆".repeat(5 - r.rating)}</span></div>
        <div class="res-meta">${esc(r.comment)}</div>
        <span class="tag ${r.sentiment === SENT.POSITIVE ? "pos" : r.sentiment === SENT.MIXED ? "mix" : "neg"}">${esc(r.sentiment)}</span>
      </div>`).join("") :
    `<div class="card"><p class="muted">No reviews yet. Completed stays can add one from Bookings.</p></div>`;
}

/* ---------- tabs & init ---------- */
function switchTab(name) {
  document.querySelectorAll(".tab").forEach(t => t.classList.toggle("active", t.dataset.tab === name));
  document.querySelectorAll(".panel").forEach(p => p.classList.toggle("active", p.id === "tab-" + name));
  if (name === "outlook") renderOutlook();
  if (name === "insights") renderInsights();
}

async function init() {
  state = loadState();
  if (!state.rooms.length) {
    try {
      const res = await fetch("/api/rooms");
      const data = await res.json();
      state.rooms = data.rooms || [];
    } catch (e) {
      state.rooms = [];
    }
    if (!state.rooms.length) {
      // minimal fallback if the API is unreachable
      state.rooms = [
        { id: 1, roomNumber: "101", name: "Garden Standard", category: "Standard", capacity: 2, nightlyRateKes: 8500, amenities: "Queen bed, Wi-Fi, garden view", condition: "Ready" },
        { id: 4, roomNumber: "203", name: "City Deluxe", category: "Deluxe", capacity: 3, nightlyRateKes: 14500, amenities: "King bed, breakfast, city view", condition: "Ready" },
        { id: 6, roomNumber: "301", name: "Family Suite", category: "Suite", capacity: 5, nightlyRateKes: 24500, amenities: "Two bedrooms, kitchenette, breakfast", condition: "Ready" }
      ];
    }
    saveState();
  }
  try {
    const res = await fetch("/api/helpers");
    const data = await res.json();
    helpers = data.helpers || [];
  } catch (e) { helpers = []; }

  const t = todayStr();
  document.getElementById("sCheckIn").value = t;
  document.getElementById("sCheckOut").value = addDays(t, 2);
  document.getElementById("pDate").value = addDays(t, 14);

  const statuses = Object.values(RES);
  document.getElementById("rStatus").innerHTML =
    `<option value="">All statuses</option>` + statuses.map(s => `<option>${s}</option>`).join("");

  document.querySelectorAll(".tab").forEach(tab =>
    tab.addEventListener("click", () => switchTab(tab.dataset.tab)));
  document.getElementById("sSearch").addEventListener("click", doSearch);
  document.getElementById("sRecommend").addEventListener("click", doRecommend);
  document.getElementById("bConfirm").addEventListener("click", confirmBooking);
  document.getElementById("bCancel").addEventListener("click", () => {
    document.getElementById("bookPanel").classList.add("hidden"); selectedRoom = null;
  });
  document.getElementById("rSearch").addEventListener("input", renderBookings);
  document.getElementById("rStatus").addEventListener("change", renderBookings);
  document.getElementById("tAdd").addEventListener("click", addTask);
  document.getElementById("pCalc").addEventListener("click", calcPricing);
  document.getElementById("hAsk").addEventListener("click", askHelper);
  document.getElementById("hQuestion").addEventListener("keydown", e => {
    if (e.key === "Enter") askHelper();
  });
  document.getElementById("resetBtn").addEventListener("click", () => {
    if (confirm("Reset all demo data? This clears bookings, invoices, tasks, and reviews.")) {
      localStorage.removeItem(LS_KEY);
      location.reload();
    }
  });

  renderOps();
  renderBookings();
  renderOutlook();
  doSearch();
}

document.addEventListener("DOMContentLoaded", init);
