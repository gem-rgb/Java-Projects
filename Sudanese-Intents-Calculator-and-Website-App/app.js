/* Sudanese Toolkit — web prototype.
 * Ports CalculatorActivity (two-operand arithmetic) and IntentsActivity
 * (simulated call/SMS/email/share/camera/STK intents) plus the WebsiteActivity
 * WebView as an in-app browser restricted to bundled demo pages.
 * Calculation history persists in localStorage.
 */
"use strict";

const LS_KEY = "sudanese-toolkit-history-v1";
let history = [];

function esc(s) {
  return String(s).replace(/[&<>"']/g, c =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}
function loadHistory() {
  try { history = JSON.parse(localStorage.getItem(LS_KEY)) || []; }
  catch (e) { history = []; }
}
function saveHistory() {
  history = history.slice(-10);
  localStorage.setItem(LS_KEY, JSON.stringify(history));
}
function renderHistory() {
  const el = document.getElementById("calcHistory");
  el.innerHTML = history.length ? history.slice().reverse().map(h => `
    <div class="h-item">${esc(h.expr)}<span class="ans">= ${esc(h.answer)}</span></div>`).join("")
    : `<p class="muted">No calculations yet.</p>`;
}
function addHistory(expr, answer) {
  history.push({ expr, answer });
  saveHistory(); renderHistory();
}

/* ---------- calculator (CalculatorActivity port) ---------- */
function calc(op) {
  const err = document.getElementById("calcError");
  err.textContent = "";
  const f = document.getElementById("num1").value.trim();
  const s = document.getElementById("num2").value.trim();
  const display = document.getElementById("calcDisplay");
  // Mirrors the Android validation: both fields required.
  if (!f) { err.textContent = "Please fill the first number field."; document.getElementById("num1").focus(); return; }
  if (!s) { err.textContent = "Please fill the second number field."; document.getElementById("num2").focus(); return; }
  const a = Number(f), b = Number(s);
  if (Number.isNaN(a) || Number.isNaN(b)) { err.textContent = "Please enter valid numbers."; return; }
  let v;
  switch (op) {
    case "+": v = a + b; break;
    case "-": v = a - b; break;
    case "*": v = a * b; break;
    case "/":
      if (b === 0) { err.textContent = "Division by zero is undefined."; return; }
      v = a / b; break;
  }
  const ans = Number.isInteger(v) ? String(v) : String(Number(v.toPrecision(12)));
  display.textContent = ans;
  addHistory(f + " " + ({ "+": "+", "-": "−", "*": "×", "/": "÷" }[op]) + " " + s, ans);
}

/* ---------- intents (IntentsActivity port — simulated) ---------- */
function logIntent(kind, text) {
  const log = document.getElementById("intentLog");
  log.insertAdjacentHTML("beforeend",
    `<div class="msg q">${esc(kind)}</div><div class="msg a">${esc(text)}</div>`);
  log.scrollTop = log.scrollHeight;
}
function fireIntent(kind) {
  const phone = document.getElementById("iPhone").value.trim();
  const email = document.getElementById("iEmail").value.trim();
  const sms = document.getElementById("iSms").value;
  const subj = document.getElementById("iSubj").value;
  const body = document.getElementById("iEmailBody").value;
  const share = document.getElementById("iShare").value;
  switch (kind) {
    case "sms":
      logIntent("ACTION_SENDTO smsto:" + phone,
        "Would open the SMS app to " + phone + " with body: \"" + sms + "\"");
      break;
    case "email":
      logIntent("ACTION_SENDTO mailto:" + email,
        "Would open the email app to " + email + " — subject: \"" + subj + "\", body: \"" + body + "\"");
      break;
    case "share":
      if (navigator.share) {
        navigator.share({ title: "Shared from Sudanese Toolkit", text: share })
          .then(() => logIntent("ACTION_SEND text/plain", "Shared via Web Share API: \"" + share + "\""))
          .catch(() => {});
      } else {
        logIntent("ACTION_SEND text/plain", "Would share text: \"" + share + "\"");
      }
      break;
    case "dial":
      logIntent("ACTION_DIAL tel:" + phone,
        "Would open the dialer with tel:" + phone + " (no call placed).");
      break;
    case "call":
      logIntent("ACTION_CALL tel:" + phone,
        "Would request CALL_PHONE permission, then call " + phone + ". Simulated — nothing is dialed.");
      break;
    case "camera":
      logIntent("MediaStore.ACTION_IMAGE_CAPTURE",
        "Would launch the camera app for a photo (startActivityForResult requestCode 1). Simulated here.");
      break;
    case "stk":
      logIntent("getLaunchIntentForPackage(\"com.android.stk\")",
        "Would try to launch the STK/USSD toolkit app. Simulated — no carrier session is opened.");
      break;
  }
}

/* ---------- web view (WebsiteActivity port) ---------- */
const ALLOWED_PAGES = ["/demo/home", "/demo/home.html", "/demo/sudan", "/demo/sudan.html"];
function openPage(url) {
  const err = document.getElementById("webError");
  err.textContent = "";
  let u = (url || "").trim();
  if (!u) u = "/demo/home";
  if (!u.startsWith("/")) u = "/" + u;
  if (!ALLOWED_PAGES.includes(u)) {
    err.textContent = "Only bundled demo pages are allowed: /demo/home, /demo/sudan";
    return;
  }
  document.getElementById("webUrl").value = u;
  document.getElementById("webFrame").src = u;
}

/* ---------- init ---------- */
function init() {
  loadHistory();
  renderHistory();

  document.querySelectorAll("[data-op]").forEach(b =>
    b.addEventListener("click", () => calc(b.dataset.op)));
  document.getElementById("clearHist").addEventListener("click", () => {
    history = []; saveHistory(); renderHistory();
  });
  document.querySelectorAll("[data-intent]").forEach(b =>
    b.addEventListener("click", () => fireIntent(b.dataset.intent)));
  document.getElementById("webGo").addEventListener("click", () => openPage(document.getElementById("webUrl").value));
  document.querySelectorAll("[data-page]").forEach(b =>
    b.addEventListener("click", () => openPage(b.dataset.page)));
  document.querySelectorAll(".tab").forEach(t =>
    t.addEventListener("click", () => {
      document.querySelectorAll(".tab").forEach(x => x.classList.toggle("active", x === t));
      document.querySelectorAll(".panel").forEach(p =>
        p.classList.toggle("active", p.id === "tab-" + t.dataset.tab));
    }));

  openPage("/demo/home");
}

document.addEventListener("DOMContentLoaded", init);
