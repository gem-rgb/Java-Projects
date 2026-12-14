const providerSelect = document.querySelector("#provider");
const monthInput = document.querySelector("#month");
const refreshButton = document.querySelector("#refresh");
const notice = document.querySelector("#notice");
const total = document.querySelector("#total");
const periodLabel = document.querySelector("#period-label");
const source = document.querySelector("#source");
const serviceCount = document.querySelector("#service-count");
const services = document.querySelector("#services");

const STORAGE_KEY = "cloudscope-preferences-v1";

const saved = loadPreferences();
providerSelect.value = saved.provider ?? "mock";
monthInput.value = saved.month ?? new Date().toISOString().slice(0, 7);

refreshButton.addEventListener("click", loadReport);
providerSelect.addEventListener("change", savePreferencesAndLoad);
monthInput.addEventListener("change", savePreferencesAndLoad);
loadReport();

function loadPreferences() {
  try {
    const parsed = JSON.parse(localStorage.getItem(STORAGE_KEY) || "{}");
    return parsed && typeof parsed === "object" ? parsed : {};
  } catch {
    return {};
  }
}

function savePreferencesAndLoad() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify({
      provider: providerSelect.value,
      month: monthInput.value,
    }));
  } catch {
    // localStorage may be unavailable; preferences simply won't persist.
  }
  loadReport();
}

async function loadReport() {
  refreshButton.disabled = true;
  notice.hidden = true;
  services.replaceChildren(makeMessage("Fetching provider data…"));

  const query = new URLSearchParams({
    provider: providerSelect.value,
    month: monthInput.value,
  });

  try {
    const response = await fetch(`/api/costs?${query}`);
    const report = await response.json();
    if (!response.ok) {
      throw new Error(report.error || "The report could not be loaded.");
    }
    renderReport(report);
  } catch (error) {
    notice.textContent = error.message;
    notice.hidden = false;
    total.textContent = "—";
    source.textContent = "Unavailable";
    periodLabel.textContent = "No report data";
    serviceCount.textContent = "0 services";
    services.replaceChildren(makeMessage("Check the provider settings and try again."));
  } finally {
    refreshButton.disabled = false;
  }
}

function renderReport(report) {
  const formatter = new Intl.NumberFormat(undefined, {
    style: "currency",
    currency: report.currency,
    maximumFractionDigits: 2,
  });
  total.textContent = formatter.format(report.total);
  periodLabel.textContent = `${formatMonth(report.period)}${report.isSample ? " · sample" : ""}`;
  source.textContent = report.source;
  serviceCount.textContent = `${report.services.length} ${report.services.length === 1 ? "service" : "services"}`;

  if (report.services.length === 0) {
    services.replaceChildren(makeMessage("No provider usage was returned for this billing month."));
    return;
  }

  const largest = Math.max(...report.services.map((item) => item.amount), 1);
  services.replaceChildren(
    ...report.services.map((item, index) => {
      const row = document.createElement("article");
      row.className = "service-row";
      row.style.animationDelay = `${Math.min(index * 35, 350)}ms`;

      const name = document.createElement("span");
      name.className = "service-name";
      name.textContent = item.name;

      const track = document.createElement("span");
      track.className = "bar-track";
      track.setAttribute("aria-label", `${Math.round((item.amount / largest) * 100)} percent of top service`);
      const fill = document.createElement("span");
      fill.className = "bar-fill";
      fill.style.width = `${Math.max((item.amount / largest) * 100, 1)}%`;
      track.append(fill);

      const amount = document.createElement("span");
      amount.className = "service-amount";
      amount.textContent = formatter.format(item.amount);

      row.append(name, track, amount);
      return row;
    }),
  );
}

function makeMessage(text) {
  const message = document.createElement("p");
  message.className = "empty-state";
  message.textContent = text;
  return message;
}

function formatMonth(month) {
  const date = new Date(`${month}-01T00:00:00Z`);
  return new Intl.DateTimeFormat(undefined, {
    month: "long",
    year: "numeric",
    timeZone: "UTC",
  }).format(date);
}
