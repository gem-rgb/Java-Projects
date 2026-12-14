/* Rwanda Student Portal — web prototype.
 * Firebase Auth + Realtime Database are replaced by browser localStorage.
 * Demo account seeded on first run: demo@school.rw / demo1234.
 * Student seed data is served by StudentPortalServer at GET /api/students.
 */
(function () {
  "use strict";

  var USERS_KEY = "rw_portal_users_v1";
  var SESSION_KEY = "rw_portal_session_v1";
  var STUDENTS_KEY = "rw_portal_students_v1";
  var DEMO_EMAIL = "demo@school.rw";
  var DEMO_PASSWORD = "demo1234";

  var authView = document.getElementById("authView");
  var portalView = document.getElementById("portalView");
  var toast = document.getElementById("toast");

  /* ---------- helpers ---------- */

  function esc(s) {
    return String(s == null ? "" : s)
      .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
  }

  function showToast(msg) {
    toast.textContent = msg;
    toast.classList.add("show");
    setTimeout(function () { toast.classList.remove("show"); }, 2500);
  }

  function notice(el, msg, ok) {
    el.textContent = msg || "";
    el.className = "notice " + (ok ? "ok" : "err");
  }

  function loadJSON(key, fallback) {
    var raw = localStorage.getItem(key);
    if (!raw) return fallback;
    try { return JSON.parse(raw); } catch (e) { return fallback; }
  }

  function saveJSON(key, val) { localStorage.setItem(key, JSON.stringify(val)); }

  /* ---------- auth ---------- */

  function seedDemoUser() {
    var users = loadJSON(USERS_KEY, null);
    if (!users) {
      users = [{
        id: "usr-demo",
        name: "Demo Teacher",
        email: DEMO_EMAIL,
        phone: "+250 788 000 000",
        password: DEMO_PASSWORD
      }];
      saveJSON(USERS_KEY, users);
    }
    return users;
  }

  function currentUser() {
    var email = localStorage.getItem(SESSION_KEY);
    if (!email) return null;
    return (loadJSON(USERS_KEY, []) || []).find(function (u) {
      return u.email.toLowerCase() === email.toLowerCase();
    }) || null;
  }

  function switchTab(which) {
    document.getElementById("tabLogin").classList.toggle("active", which === "login");
    document.getElementById("tabRegister").classList.toggle("active", which === "register");
    document.getElementById("loginForm").hidden = which !== "login";
    document.getElementById("registerForm").hidden = which !== "register";
    document.getElementById("resetForm").hidden = true;
    document.getElementById("showReset").style.display = which === "login" ? "" : "none";
  }

  document.getElementById("tabLogin").addEventListener("click", function () { switchTab("login"); });
  document.getElementById("tabRegister").addEventListener("click", function () { switchTab("register"); });
  document.getElementById("showReset").addEventListener("click", function () {
    document.getElementById("loginForm").hidden = true;
    document.getElementById("registerForm").hidden = true;
    document.getElementById("resetForm").hidden = false;
    document.getElementById("tabLogin").classList.remove("active");
    document.getElementById("tabRegister").classList.remove("active");
  });

  document.getElementById("loginForm").addEventListener("submit", function (e) {
    e.preventDefault();
    var users = seedDemoUser();
    var email = document.getElementById("loginEmail").value.trim().toLowerCase();
    var pw = document.getElementById("loginPassword").value;
    var user = users.find(function (u) { return u.email.toLowerCase() === email; });
    if (!user || user.password !== pw) {
      notice(document.getElementById("loginNotice"), "Invalid email or password.");
      return;
    }
    localStorage.setItem(SESSION_KEY, user.email);
    enterPortal();
  });

  document.getElementById("registerForm").addEventListener("submit", function (e) {
    e.preventDefault();
    var users = seedDemoUser();
    var name = document.getElementById("regName").value.trim();
    var email = document.getElementById("regEmail").value.trim().toLowerCase();
    var phone = document.getElementById("regPhone").value.trim();
    var pw = document.getElementById("regPassword").value;
    if (!name) { notice(document.getElementById("registerNotice"), "Name is required."); return; }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      notice(document.getElementById("registerNotice"), "Enter a valid email."); return;
    }
    if (phone.replace(/\D/g, "").length < 7) {
      notice(document.getElementById("registerNotice"), "Enter a valid phone number."); return;
    }
    if (pw.length < 6) {
      notice(document.getElementById("registerNotice"), "Password must be at least 6 characters."); return;
    }
    if (users.some(function (u) { return u.email === email; })) {
      notice(document.getElementById("registerNotice"), "An account with this email already exists."); return;
    }
    users.push({ id: "usr-" + Date.now(), name: name, email: email, phone: phone, password: pw });
    saveJSON(USERS_KEY, users);
    localStorage.setItem(SESSION_KEY, email);
    showToast("Account created. Welcome!");
    enterPortal();
  });

  document.getElementById("resetForm").addEventListener("submit", function (e) {
    e.preventDefault();
    var users = seedDemoUser();
    var email = document.getElementById("resetEmail").value.trim().toLowerCase();
    var pw = document.getElementById("resetPassword").value;
    var user = users.find(function (u) { return u.email === email; });
    if (!user) {
      notice(document.getElementById("resetNotice"), "No account found for that email."); return;
    }
    if (pw.length < 6) {
      notice(document.getElementById("resetNotice"), "Password must be at least 6 characters."); return;
    }
    user.password = pw;
    saveJSON(USERS_KEY, users);
    notice(document.getElementById("resetNotice"), "Password updated (demo — no email sent).", true);
    document.getElementById("resetPassword").value = "";
  });

  document.getElementById("logoutBtn").addEventListener("click", function () {
    localStorage.removeItem(SESSION_KEY);
    portalView.hidden = true;
    authView.hidden = false;
    switchTab("login");
    document.getElementById("loginPassword").value = "";
    notice(document.getElementById("loginNotice"), "", true);
  });

  /* ---------- portal / students ---------- */

  var tbody = document.getElementById("studentsBody");
  var emptyState = document.getElementById("emptyState");
  var stats = document.getElementById("stats");
  var searchInput = document.getElementById("searchInput");
  var studentModal = document.getElementById("studentModal");
  var editingId = null;

  function enterPortal() {
    var user = currentUser();
    document.getElementById("userBadge").textContent =
      "Signed in as " + (user ? user.name + " (" + user.email + ")" : "demo user");
    authView.hidden = true;
    portalView.hidden = false;
    seedStudents();
    renderStudents();
  }

  function seedStudents() {
    if (localStorage.getItem(STUDENTS_KEY)) return;
    fetch("/api/students")
      .then(function (r) { if (!r.ok) throw new Error("bad"); return r.json(); })
      .then(function (data) {
        if (Array.isArray(data) && data.length) {
          saveJSON(STUDENTS_KEY, data);
        } else {
          saveJSON(STUDENTS_KEY, []);
        }
        renderStudents();
      })
      .catch(function () {
        saveJSON(STUDENTS_KEY, []);
        renderStudents();
        showToast("Student data unavailable; starting empty.");
      });
  }

  function students() { return loadJSON(STUDENTS_KEY, []) || []; }

  function renderStudents() {
    var items = students();
    var q = searchInput.value.trim().toLowerCase();
    var filtered = items.filter(function (s) {
      if (!q) return true;
      return (s.name + " " + s.adm_no + " " + s.class_name + " " + s.phone)
        .toLowerCase().indexOf(q) !== -1;
    });

    var classes = {};
    items.forEach(function (s) { classes[s.class_name] = (classes[s.class_name] || 0) + 1; });
    stats.innerHTML =
      '<div class="stat"><div class="num">' + items.length + '</div><div class="lbl">Students</div></div>' +
      '<div class="stat"><div class="num">' + Object.keys(classes).length + '</div><div class="lbl">Classes</div></div>' +
      '<div class="stat"><div class="num">' + filtered.length + '</div><div class="lbl">Shown</div></div>';

    tbody.innerHTML = "";
    emptyState.hidden = filtered.length > 0;
    filtered.forEach(function (s) {
      var tr = document.createElement("tr");
      tr.innerHTML =
        "<td><strong>" + esc(s.name) + "</strong></td>" +
        "<td>" + esc(s.adm_no) + "</td>" +
        "<td><span class='badge blue'>" + esc(s.class_name) + "</span></td>" +
        "<td>" + esc(s.phone) + "</td>" +
        '<td style="white-space:nowrap;">' +
          '<button data-act="edit" data-id="' + esc(s.id) + '" style="margin-right:.35rem;">Edit</button>' +
          '<button class="danger" data-act="del" data-id="' + esc(s.id) + '">Delete</button>' +
        "</td>";
      tbody.appendChild(tr);
    });

    tbody.querySelectorAll("[data-act]").forEach(function (btn) {
      btn.addEventListener("click", function () {
        var id = btn.getAttribute("data-id");
        var act = btn.getAttribute("data-act");
        var list = students();
        if (act === "del") {
          if (!confirm("Delete this student record?")) return;
          saveJSON(STUDENTS_KEY, list.filter(function (s) { return s.id !== id; }));
          renderStudents();
          showToast("Student record deleted.");
        } else {
          openStudentModal(list.find(function (s) { return s.id === id; }));
        }
      });
    });
  }

  function openStudentModal(s) {
    editingId = s ? s.id : null;
    document.getElementById("studentModalTitle").textContent = s ? "Edit Student" : "Add Student";
    document.getElementById("sName").value = s ? s.name : "";
    document.getElementById("sAdm").value = s ? s.adm_no : "";
    document.getElementById("sClass").value = s ? s.class_name : "S1 A";
    document.getElementById("sPhone").value = s ? s.phone : "";
    studentModal.classList.add("open");
  }

  document.getElementById("addStudentBtn").addEventListener("click", function () { openStudentModal(null); });
  document.getElementById("studentModalCancel").addEventListener("click", function () {
    studentModal.classList.remove("open"); editingId = null;
  });
  studentModal.addEventListener("click", function (e) {
    if (e.target === studentModal) { studentModal.classList.remove("open"); editingId = null; }
  });
  searchInput.addEventListener("input", renderStudents);

  document.getElementById("studentModalSave").addEventListener("click", function () {
    var name = document.getElementById("sName").value.trim();
    var adm = document.getElementById("sAdm").value.trim();
    var cls = document.getElementById("sClass").value;
    var phone = document.getElementById("sPhone").value.trim();

    if (!name) { showToast("Student name is required."); return; }
    if (!adm) { showToast("Admission number is required."); return; }
    if (phone.replace(/\D/g, "").length < 7) { showToast("Enter a valid phone number."); return; }

    var list = students();
    var dup = list.some(function (s) { return s.adm_no === adm && s.id !== editingId; });
    if (dup) { showToast("Admission number already exists."); return; }

    if (editingId) {
      list = list.map(function (s) {
        return s.id === editingId
          ? { id: s.id, name: name, adm_no: adm, class_name: cls, phone: phone }
          : s;
      });
      showToast("Student record updated.");
    } else {
      list.unshift({ id: "st-" + Date.now(), name: name, adm_no: adm, class_name: cls, phone: phone });
      showToast("Student record added.");
    }
    saveJSON(STUDENTS_KEY, list);
    studentModal.classList.remove("open");
    editingId = null;
    renderStudents();
  });

  /* ---------- profile ---------- */

  var profileModal = document.getElementById("profileModal");
  document.getElementById("profileBtn").addEventListener("click", function () {
    var user = currentUser();
    document.getElementById("pName").value = user ? user.name : "";
    document.getElementById("pEmail").value = user ? user.email : "";
    document.getElementById("pPhone").value = user ? user.phone : "";
    profileModal.classList.add("open");
  });
  document.getElementById("profileModalCancel").addEventListener("click", function () {
    profileModal.classList.remove("open");
  });
  profileModal.addEventListener("click", function (e) {
    if (e.target === profileModal) profileModal.classList.remove("open");
  });
  document.getElementById("profileModalSave").addEventListener("click", function () {
    var users = loadJSON(USERS_KEY, []) || [];
    var user = currentUser();
    if (!user) { profileModal.classList.remove("open"); return; }
    var name = document.getElementById("pName").value.trim();
    var email = document.getElementById("pEmail").value.trim().toLowerCase();
    var phone = document.getElementById("pPhone").value.trim();
    if (!name || !email || phone.replace(/\D/g, "").length < 7) {
      showToast("Please fill all fields with valid values."); return;
    }
    var dup = users.some(function (u) { return u.email === email && u.id !== user.id; });
    if (dup) { showToast("Another account already uses that email."); return; }
    users = users.map(function (u) {
      return u.id === user.id ? { id: u.id, name: name, email: email, phone: phone, password: u.password } : u;
    });
    saveJSON(USERS_KEY, users);
    localStorage.setItem(SESSION_KEY, email);
    profileModal.classList.remove("open");
    showToast("Profile updated.");
    if (!portalView.hidden) enterPortal();
  });

  /* ---------- boot ---------- */
  window.addEventListener("storage", function (e) {
    if (e.key === STUDENTS_KEY && !portalView.hidden) renderStudents();
  });

  seedDemoUser();
  if (currentUser()) enterPortal();
})();
