/* Accelerator Gallery — web prototype.
 * Firebase Storage is replaced by browser localStorage demo data.
 * Seed data is served by AcceleratorGalleryServer at GET /api/gallery.
 */
(function () {
  "use strict";

  var STORAGE_KEY = "accelerator_gallery_v1";
  var grid = document.getElementById("galleryGrid");
  var list = document.getElementById("galleryListBody");
  var emptyState = document.getElementById("emptyState");
  var uploadPanel = document.getElementById("uploadPanel");
  var toast = document.getElementById("toast");
  var viewToggle = document.getElementById("viewToggle");
  var isListView = false;

  var GRADIENTS = [
    ["#5b8cff", "#7c5bff"], ["#f472b6", "#a78bfa"], ["#34d399", "#0ea5e9"],
    ["#fbbf24", "#f87171"], ["#22d3ee", "#6366f1"], ["#a3e635", "#14b8a6"],
    ["#fb7185", "#f97316"], ["#818cf8", "#c084fc"]
  ];

  function esc(s) {
    return String(s == null ? "" : s)
      .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
  }

  function gradientFor(seed) {
    var g = GRADIENTS[Math.abs(Number(seed) || 0) % GRADIENTS.length];
    return "linear-gradient(135deg," + g[0] + "," + g[1] + ")";
  }

  function kindIcon(kind) {
    return kind === "video" ? "&#9654;" : kind === "document" ? "&#128196;" : "&#9638;";
  }

  function formatSize(kb) {
    if (kb >= 1024) return (kb / 1024).toFixed(1) + " MB";
    return kb + " KB";
  }

  function formatDate(iso) {
    try { return new Date(iso).toLocaleString(); } catch (e) { return iso; }
  }

  function showToast(msg) {
    toast.textContent = msg;
    toast.classList.add("show");
    setTimeout(function () { toast.classList.remove("show"); }, 2200);
  }

  function loadItems() {
    var raw = localStorage.getItem(STORAGE_KEY);
    if (raw) {
      try { return JSON.parse(raw); } catch (e) { /* fall through */ }
    }
    return null;
  }

  function saveItems(items) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(items));
    render(items);
  }

  function render(items) {
    var photos = items.filter(function (i) { return i.kind === "photo"; }).length;
    grid.innerHTML = "";
    list.innerHTML = "";
    emptyState.hidden = items.length > 0;

    items.forEach(function (item) {
      var card = document.createElement("div");
      card.className = "card thumb-card";
      card.innerHTML =
        '<div class="thumb" style="background:' + gradientFor(item.seed) + '">' +
          kindIcon(item.kind) +
          '<span class="kind-badge">' + esc(item.kind) + "</span></div>" +
        '<div class="thumb-body">' +
          '<div class="name" title="' + esc(item.name) + '">' + esc(item.name) + "</div>" +
          '<div class="meta">' + esc(item.author) + " &middot; " + formatSize(item.sizeKb) +
            " &middot; " + esc(formatDate(item.createdAt)) + "</div>" +
          '<div class="actions"><button data-act="del" data-id="' + esc(item.id) + '">Delete</button></div>' +
        "</div>";
      grid.appendChild(card);

      var tr = document.createElement("tr");
      tr.innerHTML =
        "<td>" + esc(item.name) + "</td><td>" + esc(item.kind) + "</td><td>" +
        esc(item.author) + "</td><td>" + formatSize(item.sizeKb) + "</td><td>" +
        esc(formatDate(item.createdAt)) +
        '<td><button class="danger" data-act="del" data-id="' + esc(item.id) + '">Delete</button></td>';
      list.appendChild(tr);
    });

    document.querySelectorAll("[data-act='del']").forEach(function (btn) {
      btn.addEventListener("click", function () {
        var id = btn.getAttribute("data-id");
        saveItems(items.filter(function (i) { return i.id !== id; }));
        showToast("Item removed from local gallery.");
      });
    });
  }

  function seedFromServer() {
    fetch("/api/gallery")
      .then(function (r) { if (!r.ok) throw new Error("bad status"); return r.json(); })
      .then(function (data) {
        if (Array.isArray(data) && data.length) {
          localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
          render(data);
        } else {
          render([]);
        }
      })
      .catch(function () {
        var cached = loadItems();
        render(cached || []);
        showToast("Server data unavailable; showing local demo data.");
      });
  }

  /* Simulated upload with progress bar. */
  var uploadBtn = document.getElementById("uploadBtn");
  var startUpload = document.getElementById("startUpload");
  var cancelUpload = document.getElementById("cancelUpload");
  var fileName = document.getElementById("fileName");
  var fileKind = document.getElementById("fileKind");
  var fileInput = document.getElementById("fileInput");
  var progressBar = document.getElementById("progressBar");
  var progressLabel = document.getElementById("progressLabel");
  var uploadTimer = null;

  function setProgress(pct, label) {
    progressBar.style.width = pct + "%";
    progressLabel.textContent = label;
  }

  function finishUpload() {
    clearInterval(uploadTimer);
    uploadTimer = null;
    var name = fileName.value.trim() ||
      (fileInput.files && fileInput.files[0] ? fileInput.files[0].name : "upload.bin");
    var kind = fileKind.value;
    var items = loadItems() || [];
    var item = {
      id: "up-" + Date.now(),
      name: name,
      author: "demo.user",
      mime: kind === "video" ? "video/mp4" : kind === "document" ? "application/octet-stream" : "image/jpeg",
      sizeKb: Math.floor(Math.random() * 9000) + 120,
      kind: kind,
      createdAt: new Date().toISOString(),
      seed: Math.floor(Math.random() * 97)
    };
    items.unshift(item);
    setProgress(100, "Upload complete (simulated)");
    saveItems(items);
    setTimeout(function () {
      uploadPanel.hidden = true;
      setProgress(0, "Ready");
      fileName.value = "";
      fileInput.value = "";
    }, 600);
  }

  uploadBtn.addEventListener("click", function () { uploadPanel.hidden = !uploadPanel.hidden; });
  fileInput.addEventListener("change", function () {
    if (fileInput.files && fileInput.files[0] && !fileName.value.trim()) {
      fileName.value = fileInput.files[0].name;
    }
  });
  startUpload.addEventListener("click", function () {
    if (uploadTimer) return;
    var pct = 0;
    uploadTimer = setInterval(function () {
      pct = Math.min(96, pct + Math.floor(Math.random() * 14) + 4);
      setProgress(pct, "Uploading... " + pct + "% (simulated)");
      if (pct >= 96) { clearInterval(uploadTimer); uploadTimer = null; setTimeout(finishUpload, 350); }
    }, 220);
  });
  cancelUpload.addEventListener("click", function () {
    clearInterval(uploadTimer);
    uploadTimer = null;
    setProgress(0, "Cancelled");
    uploadPanel.hidden = true;
  });

  viewToggle.addEventListener("click", function () {
    isListView = !isListView;
    grid.classList.toggle("hide", isListView);
    list.classList.toggle("show", isListView);
    viewToggle.textContent = isListView ? "Grid View" : "List View";
  });

  window.addEventListener("storage", function (e) {
    if (e.key === STORAGE_KEY) {
      var items = loadItems();
      if (items) render(items);
    }
  });

  seedFromServer();
})();
