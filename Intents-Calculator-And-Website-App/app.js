/* Intents Lab — web prototype.
 * The math engines are faithful JavaScript ports of the Android sources:
 *   ScientificCalculator.java, MatrixCalculator.java,
 *   SetCalculator.java, AutomataSimulator.java
 * Calculator history persists in localStorage (last 8 entries).
 */
"use strict";

const LS_KEY = "intents-lab-history-v1";

function esc(s) {
  return String(s).replace(/[&<>"']/g, c =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}
function finite(v) {
  if (Number.isNaN(v) || !Number.isFinite(v))
    throw new Error("The result is outside the real number range.");
  return v;
}
function fmtNum(v) {
  if (Number.isNaN(v) || !Number.isFinite(v))
    throw new Error("The result is outside the real number range.");
  const nearest = Math.round(v);
  if (nearest !== 0 && Math.abs(v - nearest) <= 1e-12 * Math.max(1, Math.abs(v)) && Math.abs(nearest) <= Number.MAX_SAFE_INTEGER)
    return String(nearest);
  // mimic %.6g then strip trailing zeros
  let s = Number(v.toPrecision(6)).toString();
  return s;
}

/* ================= ScientificCalculator port ================= */
function evaluateExpression(expression, degrees) {
  const p = new SciParser(expression, degrees);
  const value = p.parseExpression();
  p.skipWhitespace();
  if (!p.isAtEnd())
    throw new Error("Unexpected input at position " + (p.position + 1));
  return finite(value);
}

class SciParser {
  constructor(expression, degrees) {
    if (expression == null || expression.trim() === "")
      throw new Error("Enter an expression.");
    this.input = expression;
    this.degrees = degrees;
    this.position = 0;
  }
  parseExpression() {
    let value = this.parseTerm();
    for (;;) {
      this.skipWhitespace();
      if (this.consume('+')) value = finite(value + this.parseTerm());
      else if (this.consume('-')) value = finite(value - this.parseTerm());
      else return value;
    }
  }
  parseTerm() {
    let value = this.parseUnary();
    for (;;) {
      this.skipWhitespace();
      if (this.consume('*')) value = finite(value * this.parseUnary());
      else if (this.consume('/')) {
        const d = this.parseUnary();
        if (d === 0) throw new Error("Division by zero is undefined.");
        value = finite(value / d);
      } else if (this.consume('%')) {
        const d = this.parseUnary();
        if (d === 0) throw new Error("Remainder by zero is undefined.");
        value = finite(value % d);
      } else return value;
    }
  }
  parseUnary() {
    this.skipWhitespace();
    if (this.consume('+')) return this.parseUnary();
    if (this.consume('-')) return finite(-this.parseUnary());
    return this.parsePower();
  }
  parsePower() {
    let value = this.parsePostfix();
    this.skipWhitespace();
    if (this.consume('^')) value = finite(Math.pow(value, this.parseUnary()));
    return value;
  }
  parsePostfix() {
    let value = this.parsePrimary();
    for (;;) {
      this.skipWhitespace();
      if (!this.consume('!')) return value;
      if (value < 0 || value !== Math.round(value) || value > 170)
        throw new Error("Factorial requires a whole number from 0 to 170.");
      let f = 1;
      for (let i = 2; i <= value; i++) f *= i;
      value = f;
    }
  }
  parsePrimary() {
    this.skipWhitespace();
    if (this.consume('(')) {
      const value = this.parseExpression();
      this.skipWhitespace();
      this.require(')', "Missing closing parenthesis.");
      return value;
    }
    if (this.position < this.input.length &&
        (/[0-9.]/.test(this.input[this.position]))) {
      return this.parseNumber();
    }
    const name = this.parseIdentifier();
    if (!name) throw new Error("Expected a number, constant, or function at position " + (this.position + 1));
    const id = name.toLowerCase();
    this.skipWhitespace();
    if (id === "pi" || id === "π") return Math.PI;
    if (id === "e") return Math.E;
    this.require('(', "Function " + name + " requires parentheses.");
    const arg = this.parseExpression();
    this.skipWhitespace();
    this.require(')', "Missing closing parenthesis for " + name + ".");
    return this.applyFunction(id, arg);
  }
  applyFunction(fn, arg) {
    const toRad = v => this.degrees ? v * Math.PI / 180 : v;
    const fromRad = v => this.degrees ? v * 180 / Math.PI : v;
    switch (fn) {
      case "sin": return finite(Math.sin(toRad(arg)));
      case "cos": return finite(Math.cos(toRad(arg)));
      case "tan": {
        const r = toRad(arg);
        if (Math.abs(Math.cos(r)) < 1e-15) throw new Error("Tangent is undefined at this angle.");
        return finite(Math.tan(r));
      }
      case "asin": return finite(fromRad(Math.asin(arg)));
      case "acos": return finite(fromRad(Math.acos(arg)));
      case "atan": return finite(fromRad(Math.atan(arg)));
      case "sqrt":
        if (arg < 0) throw new Error("Square root requires a non-negative value.");
        return Math.sqrt(arg);
      case "abs": return Math.abs(arg);
      case "ln":
        if (arg <= 0) throw new Error("Natural logarithm requires a positive value.");
        return Math.log(arg);
      case "log":
        if (arg <= 0) throw new Error("Logarithm requires a positive value.");
        return Math.log10(arg);
      case "exp": return finite(Math.exp(arg));
      default: throw new Error("Unknown function: " + fn);
    }
  }
  parseNumber() {
    const start = this.position;
    let hasDigit = false;
    while (this.position < this.input.length && /[0-9]/.test(this.input[this.position])) {
      hasDigit = true; this.position++;
    }
    if (this.position < this.input.length && this.input[this.position] === '.') {
      this.position++;
      while (this.position < this.input.length && /[0-9]/.test(this.input[this.position])) {
        hasDigit = true; this.position++;
      }
    }
    if (!hasDigit) throw new Error("Invalid number at position " + (start + 1));
    if (this.position < this.input.length &&
        (this.input[this.position] === 'e' || this.input[this.position] === 'E')) {
      const expPos = this.position++;
      if (this.position < this.input.length &&
          (this.input[this.position] === '+' || this.input[this.position] === '-')) this.position++;
      const expStart = this.position;
      while (this.position < this.input.length && /[0-9]/.test(this.input[this.position])) this.position++;
      if (expStart === this.position) this.position = expPos;
    }
    const text = this.input.substring(start, this.position);
    const value = Number(text);
    if (Number.isNaN(value)) throw new Error("Invalid number at position " + (start + 1));
    return finite(value);
  }
  parseIdentifier() {
    this.skipWhitespace();
    const start = this.position;
    while (this.position < this.input.length && /[A-Za-zπ]/.test(this.input[this.position])) this.position++;
    return this.input.substring(start, this.position);
  }
  skipWhitespace() {
    while (this.position < this.input.length && /\s/.test(this.input[this.position])) this.position++;
  }
  consume(ch) {
    if (this.position < this.input.length && this.input[this.position] === ch) {
      this.position++; return true;
    }
    return false;
  }
  require(ch, msg) {
    if (!this.consume(ch)) throw new Error(msg);
  }
  isAtEnd() { return this.position >= this.input.length; }
}

/* ================= MatrixCalculator port ================= */
const MAX_DIM = 8;
const MATRIX_OPS = ["ADD", "SUBTRACT", "MULTIPLY", "TRANSPOSE", "DETERMINANT", "INVERSE", "RREF", "RANK"];

function parseMatrix(input) {
  if (input == null || input.trim() === "")
    throw new Error("Enter a matrix, for example 1,2;3,4.");
  const rows = input.trim().split(";");
  if (rows.length > MAX_DIM) throw new Error("Matrices are limited to 8 rows.");
  const tokens = rows.map(r => r.trim().split(","));
  const cols = tokens[0].length;
  for (const t of tokens) {
    if (t.length !== cols) throw new Error("Every matrix row must have the same number of columns.");
  }
  if (cols === 0 || cols > MAX_DIM) throw new Error("Matrices are limited to 8 columns.");
  return tokens.map(row => row.map(tok => {
    const t = tok.trim();
    if (!t) throw new Error("Matrix entries cannot be empty.");
    const v = Number(t);
    if (Number.isNaN(v)) throw new Error("Invalid matrix entry: " + t);
    if (!Number.isFinite(v)) throw new Error("Matrix entries must be finite numbers.");
    return v;
  }));
}

function sameShape(a, b) {
  return a.length === b.length && a[0].length === b[0].length;
}
function requireSameShape(a, b) {
  if (!sameShape(a, b)) throw new Error("Both matrices must have the same dimensions.");
}
function requireSquare(m) {
  if (m.length !== m[0].length) throw new Error("This operation requires a square matrix.");
}
function copyMatrix(m) { return m.map(r => r.slice()); }
function swapRows(m, i, j) { const t = m[i]; m[i] = m[j]; m[j] = t; }
function pivotTolerance(m) {
  let scale = 0;
  for (const row of m) for (const v of row) scale = Math.max(scale, Math.abs(v));
  // Math.ulp(scale) ≈ scale * 2^-52
  return scale * Number.EPSILON * m.length * 8;
}

function matrixCalculate(first, second, op) {
  switch (op) {
    case "ADD":
    case "SUBTRACT": {
      requireSameShape(first, second);
      return first.map((row, r) => row.map((v, c) =>
        op === "ADD" ? v + second[r][c] : v - second[r][c]));
    }
    case "MULTIPLY": {
      if (first[0].length !== second.length)
        throw new Error("The first matrix's columns must match the second matrix's rows.");
      const out = Array.from({ length: first.length }, () => new Array(second[0].length).fill(0));
      for (let r = 0; r < first.length; r++)
        for (let c = 0; c < second[0].length; c++)
          for (let k = 0; k < second.length; k++)
            out[r][c] += first[r][k] * second[k][c];
      return out;
    }
    case "TRANSPOSE":
      return first[0].map((_, c) => first.map(row => row[c]));
    case "INVERSE": return matrixInverse(first);
    case "RREF": return rref(copyMatrix(first));
    case "RANK": return [[matrixRank(first)]];
    case "DETERMINANT": return [[matrixDet(first)]];
    default: throw new Error("Unsupported matrix operation.");
  }
}

function matrixDet(input) {
  requireSquare(input);
  const m = copyMatrix(input);
  const tol = pivotTolerance(m);
  let det = 1;
  for (let pivot = 0; pivot < m.length; pivot++) {
    let pivotRow = pivot;
    for (let r = pivot + 1; r < m.length; r++)
      if (Math.abs(m[r][pivot]) > Math.abs(m[pivotRow][pivot])) pivotRow = r;
    if (Math.abs(m[pivotRow][pivot]) <= tol) return 0;
    if (pivotRow !== pivot) { swapRows(m, pivot, pivotRow); det = -det; }
    const pv = m[pivot][pivot];
    det *= pv;
    for (let r = pivot + 1; r < m.length; r++) {
      const factor = m[r][pivot] / pv;
      for (let c = pivot + 1; c < m.length; c++) m[r][c] -= factor * m[pivot][c];
    }
  }
  return det;
}

function matrixInverse(input) {
  requireSquare(input);
  const size = input.length;
  const left = copyMatrix(input);
  const tol = pivotTolerance(left);
  const right = Array.from({ length: size }, (_, i) =>
    Array.from({ length: size }, (_, j) => i === j ? 1 : 0));
  for (let pivot = 0; pivot < size; pivot++) {
    let pivotRow = pivot;
    for (let r = pivot + 1; r < size; r++)
      if (Math.abs(left[r][pivot]) > Math.abs(left[pivotRow][pivot])) pivotRow = r;
    if (Math.abs(left[pivotRow][pivot]) <= tol)
      throw new Error("This matrix is singular and has no inverse.");
    if (pivotRow !== pivot) { swapRows(left, pivot, pivotRow); swapRows(right, pivot, pivotRow); }
    const div = left[pivot][pivot];
    for (let c = 0; c < size; c++) { left[pivot][c] /= div; right[pivot][c] /= div; }
    for (let r = 0; r < size; r++) {
      if (r === pivot) continue;
      const factor = left[r][pivot];
      for (let c = 0; c < size; c++) {
        left[r][c] -= factor * left[pivot][c];
        right[r][c] -= factor * right[pivot][c];
      }
    }
  }
  return right;
}

function eliminateColumnWise(m) {
  const tol = pivotTolerance(m);
  let pivotRow = 0;
  const cols = m[0].length;
  for (let col = 0; col < cols && pivotRow < m.length; col++) {
    let best = pivotRow;
    for (let r = pivotRow + 1; r < m.length; r++)
      if (Math.abs(m[r][col]) > Math.abs(m[best][col])) best = r;
    if (Math.abs(m[best][col]) <= tol) continue;
    swapRows(m, pivotRow, best);
    normalizePivotRow(m, pivotRow, col, tol);
    eliminateColumn(m, pivotRow, col, tol);
    pivotRow++;
  }
}
function normalizePivotRow(m, pr, pc, tol) {
  const div = m[pr][pc];
  for (let c = 0; c < m[pr].length; c++) {
    m[pr][c] /= div;
    if (Math.abs(m[pr][c]) <= tol) m[pr][c] = 0;
  }
  m[pr][pc] = 1;
}
function eliminateColumn(m, pr, pc, tol) {
  for (let r = 0; r < m.length; r++) {
    if (r === pr) continue;
    const factor = m[r][pc];
    if (Math.abs(factor) <= tol) { m[r][pc] = 0; continue; }
    for (let c = 0; c < m[r].length; c++) {
      m[r][c] -= factor * m[pr][c];
      if (Math.abs(m[r][c]) <= tol) m[r][c] = 0;
    }
  }
}
function rref(input) { const m = copyMatrix(input); eliminateColumnWise(m); return m; }
function matrixRank(input) {
  const m = rref(copyMatrix(input));
  const tol = pivotTolerance(m);
  let rank = 0;
  for (const row of m) {
    for (const v of row) {
      if (Math.abs(v) > tol) { rank++; break; }
    }
  }
  return rank;
}

function matrixSolve(coefficients, constants) {
  if (constants.length !== coefficients.length || constants[0].length !== 1)
    throw new Error("The right-hand side must be one column with one value per equation.");
  const rows = coefficients.length, cols = coefficients[0].length;
  const aug = coefficients.map((row, r) => row.concat([constants[r][0]]));
  const coefTol = pivotTolerance(coefficients);
  const constTol = pivotTolerance(constants);
  let pivotRow = 0;
  for (let col = 0; col < cols && pivotRow < rows; col++) {
    let best = pivotRow;
    for (let r = pivotRow + 1; r < rows; r++)
      if (Math.abs(aug[r][col]) > Math.abs(aug[best][col])) best = r;
    if (Math.abs(aug[best][col]) <= coefTol) continue;
    swapRows(aug, pivotRow, best);
    // normalize pivot row
    const div = aug[pivotRow][col];
    for (let c = 0; c < aug[pivotRow].length; c++) aug[pivotRow][c] /= div;
    aug[pivotRow][col] = 1;
    // eliminate in all other rows (Gauss-Jordan)
    for (let r = 0; r < rows; r++) {
      if (r === pivotRow) continue;
      const factor = aug[r][col];
      if (Math.abs(factor) <= coefTol) { aug[r][col] = 0; continue; }
      for (let c = 0; c < aug[r].length; c++) {
        aug[r][c] -= factor * aug[pivotRow][c];
        if (c < cols && Math.abs(aug[r][c]) <= coefTol) aug[r][c] = 0;
      }
    }
    pivotRow++;
  }
  for (let r = pivotRow; r < rows; r++) {
    let allZero = true;
    for (let c = 0; c < cols; c++) allZero = allZero && Math.abs(aug[r][c]) <= coefTol;
    if (allZero && Math.abs(aug[r][cols]) > constTol)
      throw new Error("This system is inconsistent; it has no solution.");
  }
  if (pivotRow < cols)
    throw new Error("This system does not have a unique solution; its variables are dependent or underdetermined.");
  return aug.slice(0, cols).map(row => [row[cols]]);
}

function formatMatrix(m) {
  return m.map(row => row.map(fmtNum).join("    ")).join("\n");
}

/* ================= SetCalculator port ================= */
function parseSet(input) {
  if (input == null) throw new Error("Enter a set, for example {a,b,c}.");
  let value = input.trim();
  if (value.startsWith("{") && value.endsWith("}")) {
    value = value.substring(1, value.length - 1).trim();
  } else if (value.startsWith("{") || value.endsWith("}")) {
    throw new Error("Use matching braces around a set.");
  }
  const set = new Set();
  if (!value) return set;
  for (const el of value.split(",")) {
    const n = el.trim();
    if (!n) throw new Error("Set elements cannot be empty.");
    set.add(n);
  }
  return set;
}
function formatSet(set) { return "{" + [...set].join(", ") + "}"; }
function setCalculate(a, b, op) {
  switch (op) {
    case "UNION": return formatSet(new Set([...a, ...b]));
    case "INTERSECTION": return formatSet(new Set([...a].filter(x => b.has(x))));
    case "DIFFERENCE": return formatSet(new Set([...a].filter(x => !b.has(x))));
    case "SYMMETRIC_DIFFERENCE":
      return formatSet(new Set([...a].filter(x => !b.has(x)).concat([...b].filter(x => !a.has(x)))));
    case "SUBSET": return [...a].every(x => b.has(x)) ? "true" : "false";
    default: throw new Error("Unsupported set operation.");
  }
}

/* ================= AutomataSimulator port ================= */
function parseList(input, label, allowEmpty) {
  if (input == null || input.trim() === "") {
    if (allowEmpty) return new Set();
    throw new Error("Enter " + label + ".");
  }
  const values = new Set();
  for (const item of input.split(",")) {
    const v = item.trim();
    if (!v) throw new Error("Remove the empty item from " + label + ".");
    values.add(v);
  }
  return values;
}
function tokenizeInput(input, alphabet) {
  const value = input == null ? "" : input.trim();
  if (!value) return [];
  if (value.includes(" ") || value.includes(",")) return value.split(/[\s,]+/);
  const singleChar = [...alphabet].every(s => s.length === 1);
  if (singleChar) return [...value];
  return [value];
}
function simulateDfa(statesInput, alphabetInput, startState, acceptingInput, transitionsInput, inputString) {
  const states = parseList(statesInput, "states", false);
  const alphabet = parseList(alphabetInput, "alphabet", false);
  const accepting = parseList(acceptingInput, "accepting states", true);
  const start = startState == null ? "" : startState.trim();
  if (!states.has(start)) throw new Error("The start state must be in the states list.");
  for (const s of accepting) if (!states.has(s)) throw new Error("Every accepting state must be declared.");

  const transitions = new Map();
  if (transitionsInput && transitionsInput.trim()) {
    for (const entry of transitionsInput.split(";")) {
      const t = entry.trim();
      if (!t) throw new Error("Remove the empty transition entry.");
      const sides = t.split("->");
      if (sides.length !== 2) throw new Error("Use transition format state,symbol->nextState.");
      const src = sides[0].split(",");
      if (src.length !== 2) throw new Error("Use transition format state,symbol->nextState.");
      const state = src[0].trim(), symbol = src[1].trim(), next = sides[1].trim();
      if (!states.has(state) || !states.has(next))
        throw new Error("Transitions may only use declared states.");
      if (!alphabet.has(symbol))
        throw new Error("Transition symbol '" + symbol + "' is not in the alphabet.");
      const key = state + " " + symbol;
      if (transitions.has(key))
        throw new Error("This is deterministic: each state/symbol pair can have only one transition.");
      transitions.set(key, next);
    }
  }
  let current = start;
  const trace = [current];
  for (const symbol of tokenizeInput(inputString, alphabet)) {
    if (!alphabet.has(symbol))
      throw new Error("Input symbol '" + symbol + "' is not in the alphabet.");
    const next = transitions.get(current + " " + symbol);
    if (next == null) { trace.push("(no transition)"); return { accepted: false, finalState: current, trace }; }
    current = next;
    trace.push(current);
  }
  return { accepted: accepting.has(current), finalState: current, trace };
}

/* ================= UI ================= */
let history = [];

function loadHistory() {
  try { history = JSON.parse(localStorage.getItem(LS_KEY)) || []; }
  catch (e) { history = []; }
}
function saveHistory() {
  history = history.slice(-8);
  localStorage.setItem(LS_KEY, JSON.stringify(history));
}
function renderHistory() {
  const el = document.getElementById("historyList");
  el.innerHTML = history.length ? history.slice().reverse().map((h, i) => `
    <div class="h-item" data-idx="${history.length - 1 - i}">
      ${esc(h.expr)}<span class="ans">= ${esc(h.answer)}</span>
    </div>`).join("") : `<p class="muted">No calculations yet.</p>`;
  el.querySelectorAll(".h-item").forEach(item =>
    item.addEventListener("click", () => loadExpression(history[+item.dataset.idx].expr)));
}
function addHistory(expr, answer) {
  history.push({ expr, answer });
  saveHistory();
  renderHistory();
}

/* --- calculator state --- */
let sciExpr = "";
let basicState = { a: null, op: null, b: "" };
let calcMode = "basic";

function renderSci() {
  document.getElementById("sciDisplay").textContent = sciExpr || "0";
}
function sciKey(k) {
  if (k === "clear") { sciExpr = ""; document.getElementById("sciResult").textContent = ""; renderSci(); return; }
  if (k === "back") { sciExpr = sciExpr.slice(0, -1); renderSci(); return; }
  if (k === "=") {
    const degrees = document.getElementById("degToggle").checked;
    const out = document.getElementById("sciResult");
    try {
      const v = evaluateExpression(sciExpr, degrees);
      const ans = fmtNum(v);
      out.textContent = "= " + ans;
      if (sciExpr.trim()) addHistory(sciExpr, ans);
    } catch (e) {
      out.textContent = "";
      alertSafe(e.message);
    }
    return;
  }
  sciExpr += k;
  renderSci();
}
function alertSafe(msg) {
  const t = document.getElementById("calcToast");
  t.textContent = msg;
  t.classList.remove("hidden");
  clearTimeout(alertSafe._t);
  alertSafe._t = setTimeout(() => t.classList.add("hidden"), 3000);
  // also surface in the scientific result area when visible
  const out = document.getElementById("sciResult");
  if (!document.getElementById("sciCalc").classList.contains("hidden")) {
    out.style.color = "var(--danger)";
    out.textContent = msg;
    setTimeout(() => { out.style.color = ""; out.textContent = ""; }, 2500);
  }
}
function loadExpression(expr) {
  setMode("scientific");
  sciExpr = expr;
  renderSci();
  document.getElementById("sciResult").textContent = "";
}

function basicDisplay() {
  const s = basicState;
  if (s.a === null) return s.b || "0";
  return String(s.a) + " " + ({ "+": "+", "-": "−", "*": "×", "/": "÷", "%": "%" }[s.op] || "") + " " + (s.b || "");
}
function renderBasic() {
  document.getElementById("basicDisplay").textContent = basicDisplay();
}
function basicKey(k) {
  const s = basicState;
  if (k === "C") { basicState = { a: null, op: null, b: "" }; renderBasic(); return; }
  if (k === "=") {
    if (s.a === null || s.op === null || s.b === "") return;
    const b = parseFloat(s.b);
    let v;
    switch (s.op) {
      case "+": v = s.a + b; break;
      case "-": v = s.a - b; break;
      case "*": v = s.a * b; break;
      case "/":
        if (b === 0) { alertSafe("Division by zero is undefined."); return; }
        v = s.a / b; break;
      case "%":
        if (b === 0) { alertSafe("Remainder by zero is undefined."); return; }
        v = s.a % b; break;
    }
    const ans = fmtNum(v);
    addHistory(String(s.a) + s.op + s.b, ans);
    basicState = { a: null, op: null, b: ans, fresh: true };
    renderBasic();
    return;
  }
  if (["+", "-", "*", "/", "%"].includes(k)) {
    if (s.op === null && s.b !== "" && s.a === null) {
      // fresh operand shown after "=" — promote it to the left side
      s.a = parseFloat(s.b); s.b = "";
    } else if (s.b !== "") {
      // chain: evaluate pending first
      const b = parseFloat(s.b); let v;
      switch (s.op) {
        case "+": v = s.a + b; break;
        case "-": v = s.a - b; break;
        case "*": v = s.a * b; break;
        case "/": v = b === 0 ? NaN : s.a / b; break;
        case "%": v = b === 0 ? NaN : s.a % b; break;
      }
      if (!Number.isFinite(v)) { alertSafe("The result is outside the real number range."); return; }
      s.a = v; s.b = "";
    } else if (s.a === null) {
      s.a = 0;
    }
    s.op = k; renderBasic(); return;
  }
  // digits / dot
  if (s.fresh) {
    s.fresh = false;
    s.b = k === "." ? "0." : k;
    renderBasic();
    return;
  }
  if (s.a === null && s.op === null) {
    if (s.b === "0" && k !== ".") s.b = k; else s.b += k;
  } else if (s.a !== null && s.op !== null) {
    if (s.b === "0" && k !== ".") s.b = k; else s.b += k;
  }
  renderBasic();
}

function setMode(mode) {
  calcMode = mode;
  document.getElementById("basicCalc").classList.toggle("hidden", mode !== "basic");
  document.getElementById("sciCalc").classList.toggle("hidden", mode !== "scientific");
  document.querySelectorAll(".mode").forEach(b => b.classList.toggle("active", b.dataset.mode === mode));
}

/* --- matrix UI --- */
const matrixOpLabels = {
  ADD: "A + B", SUBTRACT: "A − B", MULTIPLY: "A × B", TRANSPOSE: "Aᵀ",
  DETERMINANT: "det(A)", INVERSE: "A⁻¹", RREF: "RREF(A)", RANK: "rank(A)"
};
function runMatrix(op) {
  const err = document.getElementById("matrixError");
  const out = document.getElementById("matrixResult");
  err.textContent = ""; out.textContent = "";
  try {
    const A = parseMatrix(document.getElementById("mA").value);
    let result;
    if (op === "SOLVE") {
      const B = parseMatrix(document.getElementById("mBvec").value);
      result = matrixSolve(A, B);
    } else {
      const needsB = ["ADD", "SUBTRACT", "MULTIPLY"].includes(op);
      const B = needsB ? parseMatrix(document.getElementById("mB").value) : null;
      result = matrixCalculate(A, B, op);
    }
    out.textContent = formatMatrix(result);
  } catch (e) {
    err.textContent = e.message;
  }
}

/* --- sets UI --- */
const setOpLabels = {
  UNION: "A ∪ B", INTERSECTION: "A ∩ B", DIFFERENCE: "A − B",
  SYMMETRIC_DIFFERENCE: "A △ B", SUBSET: "A ⊆ B ?"
};
function runSet(op) {
  const err = document.getElementById("setError");
  const out = document.getElementById("setResult");
  err.textContent = ""; out.textContent = "";
  try {
    const a = parseSet(document.getElementById("setA").value);
    const b = parseSet(document.getElementById("setB").value);
    out.textContent = setCalculate(a, b, op);
  } catch (e) {
    err.textContent = e.message;
  }
}

/* --- DFA UI --- */
function runDfa() {
  const err = document.getElementById("dError");
  const out = document.getElementById("dResult");
  err.textContent = ""; out.textContent = "";
  try {
    const r = simulateDfa(
      document.getElementById("dStates").value,
      document.getElementById("dAlpha").value,
      document.getElementById("dStart").value,
      document.getElementById("dAccept").value,
      document.getElementById("dTrans").value,
      document.getElementById("dInput").value
    );
    out.textContent =
      "Path: " + r.trace.join(" → ") + "\n" +
      "Final state: " + r.finalState + "\n" +
      "Result: " + (r.accepted ? "ACCEPTED" : "REJECTED");
    out.style.color = r.accepted ? "var(--accent-2)" : "var(--warn)";
  } catch (e) {
    out.style.color = "";
    err.textContent = e.message;
  }
}

/* --- clock --- */
function tick() {
  const now = new Date();
  const h12 = document.getElementById("h12").checked;
  const showTz = document.getElementById("showTz").checked;
  let h = now.getHours(), m = now.getMinutes(), s = now.getSeconds();
  let suffix = "";
  if (h12) {
    suffix = h >= 12 ? " PM" : " AM";
    h = h % 12; if (h === 0) h = 12;
  }
  document.getElementById("clockTime").textContent =
    String(h).padStart(2, "0") + ":" + String(m).padStart(2, "0") + ":" + String(s).padStart(2, "0") + suffix;
  document.getElementById("clockDate").textContent =
    now.toLocaleDateString(undefined, { weekday: "long", year: "numeric", month: "long", day: "numeric" }) +
    (showTz ? " · " + Intl.DateTimeFormat().resolvedOptions().timeZone : "");
}

/* --- intents --- */
function logIntent(kind, text) {
  const log = document.getElementById("intentLog");
  log.insertAdjacentHTML("beforeend",
    `<div class="msg q">${esc(kind)}</div><div class="msg a">${esc(text)}</div>`);
  log.scrollTop = log.scrollHeight;
}
function fireIntent(kind) {
  const phone = document.getElementById("iPhone").value.trim();
  const email = document.getElementById("iEmail").value.trim();
  const msg = document.getElementById("iMsg").value;
  const subj = document.getElementById("iSubj").value;
  const body = document.getElementById("iEmailBody").value;
  const share = document.getElementById("iShare").value;
  switch (kind) {
    case "dial":
      logIntent("ACTION_DIAL tel:" + phone,
        "Would open the dialer with tel:" + phone + " (no call placed).");
      break;
    case "call":
      logIntent("ACTION_CALL tel:" + phone,
        "Would request CALL_PHONE permission, then call " + phone + ". Simulated — nothing is dialed.");
      break;
    case "sms":
      logIntent("ACTION_SENDTO smsto:" + phone,
        "Would open the SMS app addressed to " + phone + " with body: \"" + msg + "\"");
      break;
    case "email":
      logIntent("ACTION_SENDTO mailto:" + email,
        "Would open the email app to " + email + " — subject: \"" + subj + "\", body: \"" + body + "\"");
      break;
    case "share":
      if (navigator.share) {
        navigator.share({ title: "Shared from Intents Lab", text: share })
          .then(() => logIntent("ACTION_SEND", "Shared via the Web Share API: \"" + share + "\""))
          .catch(() => {});
      } else {
        logIntent("ACTION_SEND text/plain", "Would share text: \"" + share + "\"");
      }
      break;
    case "camera":
      logIntent("MediaStore.ACTION_IMAGE_CAPTURE",
        "Would launch the camera app for a photo (requestCode 1 in the Android app). Simulated here.");
      break;
    case "stk":
      logIntent("getLaunchIntentForPackage(\"com.android.stk\")",
        "Would try to launch the STK/USSD toolkit app. Simulated — no carrier session is opened.");
      break;
  }
}

/* --- browser --- */
const ALLOWED_PAGES = ["/demo/home", "/demo/home.html", "/demo/about", "/demo/about.html"];
function openPage(url) {
  const err = document.getElementById("webError");
  err.textContent = "";
  let u = (url || "").trim();
  if (!u) u = "/demo/home";
  if (!u.startsWith("/")) u = "/" + u;
  if (!ALLOWED_PAGES.includes(u)) {
    err.textContent = "Only bundled demo pages are allowed: /demo/home, /demo/about";
    return;
  }
  document.getElementById("webUrl").value = u;
  document.getElementById("webFrame").src = u;
}

/* --- init --- */
function init() {
  loadHistory();
  renderHistory();
  renderBasic();
  renderSci();
  tick();
  setInterval(tick, 1000);

  // build matrix op buttons
  const mOps = document.getElementById("matrixOps");
  MATRIX_OPS.forEach(op => {
    const b = document.createElement("button");
    b.className = "btn secondary small";
    b.textContent = matrixOpLabels[op];
    b.addEventListener("click", () => runMatrix(op));
    mOps.appendChild(b);
  });
  const solveBtn = document.createElement("button");
  solveBtn.className = "btn small";
  solveBtn.textContent = "Solve Ax=b";
  solveBtn.addEventListener("click", () => runMatrix("SOLVE"));
  mOps.appendChild(solveBtn);

  const sOps = document.getElementById("setOps");
  Object.keys(setOpLabels).forEach(op => {
    const b = document.createElement("button");
    b.className = "btn secondary small";
    b.textContent = setOpLabels[op];
    b.addEventListener("click", () => runSet(op));
    sOps.appendChild(b);
  });

  document.querySelectorAll(".mode").forEach(b =>
    b.addEventListener("click", () => setMode(b.dataset.mode)));
  document.querySelectorAll("#basicCalc [data-b]").forEach(btn =>
    btn.addEventListener("click", () => basicKey(btn.dataset.b)));
  document.querySelectorAll("#sciCalc [data-s]").forEach(btn =>
    btn.addEventListener("click", () => sciKey(btn.dataset.s)));
  document.getElementById("clearHistory").addEventListener("click", () => {
    history = []; saveHistory(); renderHistory();
  });
  document.getElementById("degToggle").addEventListener("change", () => {
    document.getElementById("sciResult").textContent = "";
  });

  document.getElementById("dRun").addEventListener("click", runDfa);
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
}

document.addEventListener("DOMContentLoaded", init);
