/* User Directory — web prototype.
 * Firebase Realtime Database is replaced by browser localStorage.
 * Seed data is served by UserDirectoryServer at GET /api/users.
 * "Realtime" behavior is simulated with the window 'storage' event so all
 * open tabs stay in sync.
 */
(function () {
  "use strict";

  var STORAGE_KEY = "firebase_db_users_v1";
  var tbody = document.getElementById("usersBody");
  var emptyState = document.getElementById("emptyState");
  var stats = document.getElementById("stats");
  var searchInput = document.getElementById("searchInput");
  var modal = document.getElementById("userModal");
  var modalTitle = document.getElementById("modalTitle");
  var fName = document.getElementById("fName");
  var fEmail = document.getElementById("fEmail");
  var fPhone = document.getElementById("fPhone");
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
    try { return new Date(iso).toLocaleString(); } catch (e) { return iso; }
  }

  function validate(name, email, phone) {
    if (!name.trim()) return "Name is required.";
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return "Enter a valid email address.";
    if (phone.replace(/\D/g, "").length < 7) return "Phone number looks too short.";
    var dup = (loadItems() || []).some(function (u) {
      return u.email.toLowerCase() === email.toLowerCase() && u.id !== editingId;
    });
    if (dup) return "A user with this email already exists.";
    return null;
  }

  function render() {
    var items = loadItems() || [];
    var q = searchInput.value.trim().toLowerCase();
    var filtered = items.filter(function (u) {
      if (!q) return true;
      return (u.name + " " + u.email + " " + u.phone).toLowerCase().indexOf(q) !== -1;
    });

    stats.innerHTML =
      '<div class="stat"><div class="num">' + items.length + '</div><div class="lbl">Total users</div></div>' +
      '<div class="stat"><div class="num">' + filtered.length + '</div><div class="lbl">Shown</div></div>' +
      '<div class="stat"><div class="num">' + new Set(items.map(function(u){return u.email.split("@")[1];})).size + '</div><div class="lbl">Domains</div></div>';

    tbody.innerHTML = "";
    emptyState.hidden = filtered.length > 0;
    filtered.forEach(function (u) {
      var tr = document.createElement("tr");
      tr.innerHTML =
        '<td><div style="display:flex;align-items:center;gap:.6rem;">' +
          '<span class="avatar" style="' + avatarStyle(u.name) + '">' + esc(initials(u.name)) + "</span>" +
          "<strong>" + esc(u.name) + "</strong></div></td>" +
        "<td>" + esc(u.email) + "</td>" +
        "<td>" + esc(u.phone) + "</td>" +
        "<td>" + esc(formatDate(u.time)) + "</td>" +
        '<td style="white-space:nowrap;">' +
          '<button data-act="edit" data-id="' + esc(u.id) + '" style="margin-right:.35rem;">Edit</button>' +
          '<button class="danger" data-act="del" data-id="' + esc(u.id) + '">Delete</button>' +
        "</td>";
      tbody.appendChild(tr);
    });

    tbody.querySelectorAll("[data-act]").forEach(function (btn) {
      btn.addEventListener("click", function () {
        var id = btn.getAttribute("data-id");
        var act = btn.getAttribute("data-act");
        var items2 = loadItems() || [];
        if (act === "del") {
          if (!confirm("Delete this user?")) return;
          saveItems(items2.filter(function (u) { return u.id !== id; }));
          showToast("User deleted.");
        } else {
          openModal(items2.find(function (u) { return u.id === id; }));
        }
      });
    });
  }

  function openModal(user) {
    editingId = user ? user.id : null;
    modalTitle.textContent = user ? "Edit User" : "Add User";
    fName.value = user ? user.name : "";
    fEmail.value = user ? user.email : "";
    fPhone.value = user ? user.phone : "";
    modal.classList.add("open");
    fName.focus();
  }

  function closeModal() { modal.classList.remove("open"); editingId = null; }

  document.getElementById("addUserBtn").addEventListener("click", function () { openModal(null); });
  document.getElementById("modalCancel").addEventListener("click", closeModal);
  modal.addEventListener("click", function (e) { if (e.target === modal) closeModal(); });
  searchInput.addEventListener("input", render);

  document.getElementById("modalSave").addEventListener("click", function () {
    var err = validate(fName.value, fEmail.value, fPhone.value);
    if (err) { showToast(err); return; }
    var items = loadItems() || [];
    if (editingId) {
      items = items.map(function (u) {
        return u.id === editingId
          ? { id: u.id, name: fName.value.trim(), email: fEmail.value.trim(),
              phone: fPhone.value.trim(), time: u.time }
          : u;
      });
      showToast("User updated.");
    } else {
      items.unshift({
        id: "u-" + Date.now(),
        name: fName.value.trim(),
        email: fEmail.value.trim(),
        phone: fPhone.value.trim(),
        time: new Date().toISOString()
      });
      showToast("User added.");
    }
    saveItems(items);
    closeModal();
  });

  window.addEventListener("storage", function (e) {
    if (e.key === STORAGE_KEY) render();
  });

  fetch("/api/users")
    .then(function (r) { if (!r.ok) throw new Error("bad status"); return r.json(); })
    .then(function (data) {
      if (Array.isArray(data) && data.length && !localStorage.getItem(STORAGE_KEY)) {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
      }
      render();
    })
    .catch(function () {
      if (!localStorage.getItem(STORAGE_KEY)) {
        localStorage.setItem(STORAGE_KEY, "[]");
      }
      render();
      showToast("Server data unavailable; using local demo data.");
    });
})();
