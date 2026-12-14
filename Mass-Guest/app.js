/* Guest Registry — web prototype.
 * Firebase Storage/Database are replaced by browser localStorage.
 * Seed data is served by GuestRegistryServer at GET /api/guests.
 * Photo placeholders are initials avatars (no real images).
 */
(function () {
  "use strict";

  var STORAGE_KEY = "mass_guest_registry_v1";
  var tbody = document.getElementById("guestsBody");
  var emptyState = document.getElementById("emptyState");
  var stats = document.getElementById("stats");
  var searchInput = document.getElementById("searchInput");
  var modal = document.getElementById("guestModal");
  var guestAvatar = document.getElementById("guestAvatar");
  var gName = document.getElementById("gName");
  var gEmail = document.getElementById("gEmail");
  var gPhone = document.getElementById("gPhone");
  var gEvent = document.getElementById("gEvent");
  var toast = document.getElementById("toast");
  var editingId = null;

  var GRADIENTS = [
    ["#5b8cff", "#7c5bff"], ["#f472b6", "#a78bfa"], ["#34d399", "#0ea5e9"],
    ["#fbbf24", "#f87171"], ["#22d3ee", "#6366f1"], ["#a3e635", "#14b8a6"]
  ];

  function esc(s) {
    return String(s == null ? "" : s)
      .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
  }

  function showToast(msg) {
    toast.textContent = msg;
    toast.classList.add("show");
    setTimeout(function () { toast.classList.remove("show"); }, 2200);
  }

  function loadItems() {
    var raw = localStorage.getItem(STORAGE_KEY);
    if (raw) { try { return JSON.parse(raw); } catch (e) {} }
    return null;
  }

  function saveItems(items) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(items));
    render();
  }

  function initials(name) {
    return String(name || "?").split(/\s+/).slice(0, 2)
      .map(function (w) { return w.charAt(0).toUpperCase(); }).join("");
  }

  function avatarStyle(name) {
    var h = 0;
    for (var i = 0; i < name.length; i++) h = (h * 31 + name.charCodeAt(i)) >>> 0;
    var g = GRADIENTS[h % GRADIENTS.length];
    return "background:linear-gradient(135deg," + g[0] + "," + g[1] + ")";
  }

  function formatDate(iso) {
    try { return new Date(iso).toLocaleDateString(); } catch (e) { return iso; }
  }

  function validate() {
    var name = gName.value.trim();
    var email = gEmail.value.trim();
    var phone = gPhone.value.trim();
    if (!name) return "Guest name is required.";
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return "Enter a valid email address.";
    if (phone.replace(/\D/g, "").length < 7) return "Phone number looks too short.";
    var dup = (loadItems() || []).some(function (g) {
      return g.email.toLowerCase() === email.toLowerCase() && g.id !== editingId;
    });
    if (dup) return "A guest with this email is already registered.";
    return null;
  }

  function render() {
    var items = loadItems() || [];
    var q = searchInput.value.trim().toLowerCase();
    var filtered = items.filter(function (g) {
      if (!q) return true;
      return (g.name + " " + g.email + " " + g.phone + " " + g.event)
        .toLowerCase().indexOf(q) !== -1;
    });

    var checkedIn = items.filter(function (g) { return g.checkedIn; }).length;
    var events = {};
    items.forEach(function (g) { events[g.event] = (events[g.event] || 0) + 1; });
    stats.innerHTML =
      '<div class="stat"><div class="num">' + items.length + '</div><div class="lbl">Registered</div></div>' +
      '<div class="stat"><div class="num">' + checkedIn + '</div><div class="lbl">Checked in</div></div>' +
      '<div class="stat"><div class="num">' + Object.keys(events).length + '</div><div class="lbl">Events</div></div>' +
      '<div class="stat"><div class="num">' + filtered.length + '</div><div class="lbl">Shown</div></div>';

    tbody.innerHTML = "";
    emptyState.hidden = filtered.length > 0;
    filtered.forEach(function (g) {
      var tr = document.createElement("tr");
      tr.innerHTML =
        '<td><div style="display:flex;align-items:center;gap:.6rem;">' +
          '<span class="avatar" style="' + avatarStyle(g.name) + '">' + esc(initials(g.name)) + "</span>" +
          "<div><strong>" + esc(g.name) + "</strong><br>" +
          '<span style="color:var(--muted);font-size:.78rem;">' + esc(g.email) + "</span></div></div></td>" +
        "<td>" + esc(g.phone) + "</td>" +
        "<td><span class='badge blue'>" + esc(g.event) + "</span></td>" +
        "<td>" + esc(formatDate(g.registeredAt)) + "</td>" +
        "<td>" + (g.checkedIn
          ? '<span class="badge green">Checked in</span>'
          : '<span class="badge amber">Pending</span>') + "</td>" +
        '<td style="white-space:nowrap;">' +
          (g.checkedIn
            ? '<button data-act="undo" data-id="' + esc(g.id) + '">Undo</button> '
            : '<button class="primary" data-act="checkin" data-id="' + esc(g.id) + '">Check in</button> ') +
          '<button data-act="edit" data-id="' + esc(g.id) + '" style="margin-left:.35rem;">Edit</button> ' +
          '<button class="danger" data-act="del" data-id="' + esc(g.id) + '">Delete</button>' +
        "</td>";
      tbody.appendChild(tr);
    });

    tbody.querySelectorAll("[data-act]").forEach(function (btn) {
      btn.addEventListener("click", function () {
        var id = btn.getAttribute("data-id");
        var act = btn.getAttribute("data-act");
        var items2 = loadItems() || [];
        if (act === "del") {
          var g = items2.find(function (x) { return x.id === id; });
          if (!confirm("Remove " + (g ? g.name : "this guest") + " from the registry?")) return;
          saveItems(items2.filter(function (x) { return x.id !== id; }));
          showToast("Guest removed.");
        } else if (act === "checkin" || act === "undo") {
          saveItems(items2.map(function (x) {
            return x.id === id ? Object.assign({}, x, { checkedIn: act === "checkin" }) : x;
          }));
          showToast(act === "checkin" ? "Guest checked in." : "Check-in undone.");
        } else {
          openModal(items2.find(function (x) { return x.id === id; }));
        }
      });
    });
  }

  function openModal(g) {
    editingId = g ? g.id : null;
    document.getElementById("guestModalTitle").textContent = g ? "Edit Guest" : "Register Guest";
    gName.value = g ? g.name : "";
    gEmail.value = g ? g.email : "";
    gPhone.value = g ? g.phone : "";
    gEvent.value = g ? g.event : "Tech Meetup — June";
    guestAvatar.textContent = initials(gName.value || "?");
    guestAvatar.style.cssText = avatarStyle(gName.value || "?");
    modal.classList.add("open");
    gName.focus();
  }

  gName.addEventListener("input", function () {
    guestAvatar.textContent = initials(gName.value || "?");
    guestAvatar.style.cssText = avatarStyle(gName.value || "?");
  });

  document.getElementById("addGuestBtn").addEventListener("click", function () { openModal(null); });
  document.getElementById("guestModalCancel").addEventListener("click", function () {
    modal.classList.remove("open"); editingId = null;
  });
  modal.addEventListener("click", function (e) { if (e.target === modal) { modal.classList.remove("open"); editingId = null; } });
  searchInput.addEventListener("input", render);

  document.getElementById("guestModalSave").addEventListener("click", function () {
    var err = validate();
    if (err) { showToast(err); return; }
    var items = loadItems() || [];
    if (editingId) {
      items = items.map(function (g) {
        return g.id === editingId
          ? { id: g.id, name: gName.value.trim(), email: gEmail.value.trim(),
              phone: gPhone.value.trim(), event: gEvent.value,
              checkedIn: g.checkedIn, registeredAt: g.registeredAt }
          : g;
      });
      showToast("Guest updated.");
    } else {
      items.unshift({
        id: "g-" + Date.now(),
        name: gName.value.trim(),
        email: gEmail.value.trim(),
        phone: gPhone.value.trim(),
        event: gEvent.value,
        checkedIn: false,
        registeredAt: new Date().toISOString()
      });
      showToast("Guest registered.");
    }
    saveItems(items);
    modal.classList.remove("open");
    editingId = null;
  });

  window.addEventListener("storage", function (e) {
    if (e.key === STORAGE_KEY) render();
  });

  fetch("/api/guests")
    .then(function (r) { if (!r.ok) throw new Error("bad"); return r.json(); })
    .then(function (data) {
      if (Array.isArray(data) && data.length && !localStorage.getItem(STORAGE_KEY)) {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
      }
      render();
    })
    .catch(function () {
      if (!localStorage.getItem(STORAGE_KEY)) localStorage.setItem(STORAGE_KEY, "[]");
      render();
      showToast("Server data unavailable; using local demo data.");
    });
})();
