"use strict";

const STORAGE_KEY = "rwandaregistry-records-v1";
const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

let records = loadRecords();
let seedRecords = [];
let query = "";

function loadRecords() {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || "[]");
    return Array.isArray(saved) ? saved : [];
  } catch (e) { return []; }
}
function saveRecords() {
  try { localStorage.setItem(STORAGE_KEY, JSON.stringify(records)); } catch (e) { toast("Could not save — check local storage.", true); }
}
function escapeHtml(value = "") {
  return String(value).replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
  })[c]);
}

// ---- AlertDialog-style modal ----
function showModal(title, message, buttons) {
  const modal = document.getElementById("modal");
  document.getElementById("modal-title").textContent = title;
  document.getElementById("modal-message").textContent = message;
  const actions = document.getElementById("modal-actions");
  actions.innerHTML = "";
  buttons.forEach((b) => {
    const btn = document.createElement("button");
    btn.className = `btn ${b.kind || ""}`;
    btn.textContent = b.label;
    btn.addEventListener("click", () => { hideModal(); b.onClick && b.onClick(); });
    actions.appendChild(btn);
  });
  modal.classList.remove("hidden");
}
function hideModal() { document.getElementById("modal").classList.add("hidden"); }
function alertDialog(title, message) {
  showModal(title, message, [{ label: "OK", kind: "btn-primary", onClick: () => {} }]);
}
function confirmDialog(title, message, onYes) {
  showModal(title, message, [
    { label: "OYA (NO)", onClick: () => {} },
    { label: "Yego (YES)", kind: "btn-primary", onClick: onYes },
  ]);
}

let toastTimer = null;
function toast(message, isError) {
  const t = document.getElementById("toast");
  t.textContent = message;
  t.classList.toggle("error", !!isError);
  t.classList.remove("hidden");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => t.classList.add("hidden"), 2600);
}

// ---- Validation mirrors RegistrationActivity ----
function setError(inputId, errId, message) {
  const input = document.getElementById(inputId);
  const err = document.getElementById(errId);
  input.classList.toggle("invalid", !!message);
  err.textContent = message || "";
  return !message;
}

function validate() {
  const name = document.getElementById("f-name").value.trim();
  const email = document.getElementById("f-email").value.trim();
  const phone = document.getElementById("f-phone").value.trim();
  let ok = true;
  ok = setError("f-name", "err-name", name ? "" : "Please enter name") && ok;
  ok = setError("f-email", "err-email",
    !email ? "Please enter eamil" : EMAIL_RE.test(email) ? "" : "Please enter a valid email") && ok;
  ok = setError("f-phone", "err-phone",
    !phone ? "Please enter phone"
      : phone.length < 10 ? "Please enter a number with 10 or more characters" : "") && ok;
  return ok;
}

function clearForm() {
  document.getElementById("f-name").value = "";
  document.getElementById("f-email").value = "";
  document.getElementById("f-phone").value = "";
  ["f-name", "f-email", "f-phone"].forEach((id) =>
    document.getElementById(id).classList.remove("invalid"));
  ["err-name", "err-email", "err-phone"].forEach((id) =>
    document.getElementById(id).textContent = "");
}

function addRecord(e) {
  e.preventDefault();
  if (!validate()) return;
  records.push({
    id: `s${Date.now().toString(36)}${Math.floor(Math.random() * 999)}`,
    name: document.getElementById("f-name").value.trim(),
    email: document.getElementById("f-email").value.trim(),
    phone: document.getElementById("f-phone").value.trim(),
  });
  saveRecords();
  clearForm();
  renderRecords();
  alertDialog("SUCCESS!!!", "Record saved successfully");
}

function deleteByPhone() {
  const phone = document.getElementById("f-phone").value.trim();
  if (!phone) {
    setError("f-phone", "err-phone", "Please enter phone number");
    return;
  }
  const found = records.filter((r) => r.phone === phone);
  if (found.length === 0) {
    alertDialog("EMPTY DATABASE!!!", "Sorry, we did't find any student with that number.");
    return;
  }
  confirmDialog("SIBA IGIHUSHURO?", `Delete record(s) for phone ${phone}?`, () => {
    records = records.filter((r) => r.phone !== phone);
    saveRecords();
    renderRecords();
    alertDialog("SUCCESS!!!", "Record deleted successfully.");
  });
}

function deleteRow(id) {
  const rec = records.find((r) => r.id === id);
  if (!rec) return;
  confirmDialog("DELETE RECORD", `Delete ${rec.name}'s record?`, () => {
    records = records.filter((r) => r.id !== id);
    saveRecords();
    renderRecords();
    toast("Record deleted");
  });
}

function filteredRecords() {
  const q = query.trim().toLowerCase();
  if (!q) return records;
  return records.filter((r) =>
    `${r.name} ${r.phone} ${r.email}`.toLowerCase().includes(q));
}

function renderRecords() {
  document.getElementById("record-count").textContent =
    `${records.length} record${records.length === 1 ? "" : "s"} stored`;
  const shown = filteredRecords();
  const body = document.getElementById("records-body");
  if (shown.length === 0) {
    body.innerHTML = `<p class="empty-note">${records.length === 0
      ? "EMPTY DATABASE — Sorry, we found no records in the db. Use the form above to register a student."
      : "No records match this search."}</p>`;
    return;
  }
  body.innerHTML = `<div class="table-wrap"><table>
    <thead><tr><th>Amazina (Name)</th><th>Imeri (Email)</th><th>Telefone (Phone)</th><th></th></tr></thead>
    <tbody>${shown.map((r) => `<tr>
      <td>${escapeHtml(r.name)}</td>
      <td>${escapeHtml(r.email)}</td>
      <td>${escapeHtml(r.phone)}</td>
      <td><button class="row-del" data-id="${escapeHtml(r.id)}" aria-label="Delete ${escapeHtml(r.name)}">🗑</button></td>
    </tr>`).join("")}</tbody></table></div>`;
  body.querySelectorAll(".row-del").forEach((btn) => {
    btn.addEventListener("click", () => deleteRow(btn.dataset.id));
  });
}

function revealRegistry() {
  document.getElementById("registry").classList.remove("hidden");
  document.querySelector(".welcome-card").classList.add("hidden");
  document.getElementById("f-name").focus();
}

async function init() {
  try {
    const res = await fetch("/api/students");
    const meta = await res.json();
    seedRecords = Array.isArray(meta.seedRecords) ? meta.seedRecords : [];
    document.querySelector(".db-pill").textContent = `${meta.database}.${meta.table}`;
  } catch (e) { /* metadata optional */ }

  document.getElementById("btn-proceed").addEventListener("click", () => {
    confirmDialog("PROCEEDING!!!", "Are you sure you want to proceed?", revealRegistry);
  });

  document.getElementById("btn-seed").addEventListener("click", () => {
    if (records.length > 0) {
      alertDialog("DATABASE NOT EMPTY", "Records already exist. Clear them first to load samples.");
      return;
    }
    records = seedRecords.map((r, i) => ({
      id: `seed${i}`, name: r.name, email: r.email, phone: r.phone,
    }));
    saveRecords();
    renderRecords();
    toast(`${records.length} sample records loaded`);
  });

  document.getElementById("reg-form").addEventListener("submit", addRecord);
  document.getElementById("btn-delete-phone").addEventListener("click", deleteByPhone);
  document.getElementById("btn-clear").addEventListener("click", clearForm);
  document.getElementById("search").addEventListener("input", (e) => {
    query = e.target.value;
    renderRecords();
  });
  document.getElementById("modal").addEventListener("click", (e) => {
    if (e.target.id === "modal") hideModal();
  });

  renderRecords();
}

init();
