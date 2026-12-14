/* Storage Gallery — web prototype.
 * Firebase Cloud Storage / Database are replaced by browser localStorage.
 * Seed data is served by StorageGalleryServer at GET /api/images.
 */
(function () {
  "use strict";

  var STORAGE_KEY = "firebase_storage_images_v1";
  var grid = document.getElementById("galleryGrid");
  var emptyState = document.getElementById("emptyState");
  var stats = document.getElementById("stats");
  var searchInput = document.getElementById("searchInput");
  var toast = document.getElementById("toast");

  var GRADIENTS = [
    ["#5b8cff", "#7c5bff"], ["#f472b6", "#a78bfa"], ["#34d399", "#0ea5e9"],
    ["#fbbf24", "#f87171"], ["#22d3ee", "#6366f1"], ["#a3e635", "#14b8a6"],
    ["#fb7185", "#f97316"], ["#818cf8", "#c084fc"]
  ];

  var contextMenu = document.getElementById("contextMenu");
  var detailsModal = document.getElementById("detailsModal");
  var activeId = null;

  function esc(s) {
    return String(s == null ? "" : s)
      .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
  }

  function gradientFor(seed) {
    var g = GRADIENTS[Math.abs(Number(seed) || 0) % GRADIENTS.length];
    return "linear-gradient(135deg," + g[0] + "," + g[1] + ")";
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
    if (raw) { try { return JSON.parse(raw); } catch (e) {} }
    return null;
  }

  function saveItems(items) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(items));
    render();
  }

  function openDetails(id) {
    var item = (loadItems() || []).find(function (i) { return i.id === id; });
    if (!item) return;
    activeId = id;
    document.getElementById("detailsHero").style.background = gradientFor(item.seed);
    document.getElementById("detailsTitle").textContent = item.title;
    document.getElementById("detailsDesc").textContent = item.description || "No description.";
    document.getElementById("dAuthor").textContent = item.author;
    document.getElementById("dSize").textContent = formatSize(item.sizeKb);
    document.getElementById("dDate").textContent = formatDate(item.createdAt);
    document.getElementById("dDownloads").textContent = item.downloads || 0;
    document.getElementById("dId").textContent = item.id;
    detailsModal.classList.add("open");
  }

  function render() {
    var items = loadItems() || [];
    var q = searchInput.value.trim().toLowerCase();
    var filtered = items.filter(function (i) {
      if (!q) return true;
      return (i.title + " " + i.description + " " + i.author).toLowerCase().indexOf(q) !== -1;
    });

    var totalKb = items.reduce(function (a, i) { return a + (i.sizeKb || 0); }, 0);
    stats.innerHTML =
      '<div class="stat"><div class="num">' + items.length + '</div><div class="lbl">Images</div></div>' +
      '<div class="stat"><div class="num">' + formatSize(totalKb) + '</div><div class="lbl">Total size</div></div>' +
      '<div class="stat"><div class="num">' + filtered.length + '</div><div class="lbl">Shown</div></div>';

    grid.innerHTML = "";
    emptyState.hidden = filtered.length > 0;
    filtered.forEach(function (item) {
      var card = document.createElement("div");
      card.className = "card thumb-card";
      card.dataset.id = item.id;
      card.innerHTML =
        '<div class="thumb" style="background:' + gradientFor(item.seed) + '">&#9638;' +
          '<span class="kind-badge">img</span></div>' +
        '<div class="thumb-body">' +
          '<div class="name" title="' + esc(item.title) + '">' + esc(item.title) + "</div>" +
          '<div class="meta">' + esc(item.author) + " &middot; " + formatSize(item.sizeKb) +
            " &middot; " + (item.downloads || 0) + " dl</div>" +
          '<div class="actions"><button data-act="menu">&#8943; Actions</button></div>' +
        "</div>";
      card.addEventListener("contextmenu", function (e) {
        e.preventDefault();
        showContextMenu(e.clientX, e.clientY, item.id);
      });
      card.querySelector("[data-act='menu']").addEventListener("click", function (e) {
        e.stopPropagation();
        var r = e.target.getBoundingClientRect();
        showContextMenu(r.left, r.bottom + 4, item.id);
      });
      grid.appendChild(card);
    });
  }

  function showContextMenu(x, y, id) {
    activeId = id;
    contextMenu.classList.add("open");
    contextMenu.style.left = Math.min(x, window.innerWidth - 180) + "px";
    contextMenu.style.top = Math.min(y, window.innerHeight - 140) + "px";
  }

  function hideContextMenu() { contextMenu.classList.remove("open"); }

  contextMenu.addEventListener("click", function (e) {
    var btn = e.target.closest("button");
    if (!btn || !activeId) return;
    var act = btn.getAttribute("data-act");
    var items = loadItems() || [];
    var item = items.find(function (i) { return i.id === activeId; });
    if (!item) { hideContextMenu(); return; }

    if (act === "details") {
      hideContextMenu();
      openDetails(activeId);
    } else if (act === "download") {
      item.downloads = (item.downloads || 0) + 1;
      saveItems(items);
      showToast("Marked as downloaded (demo).");
    } else if (act === "delete") {
      if (!confirm("Delete \"" + item.title + "\"?")) { hideContextMenu(); return; }
      saveItems(items.filter(function (i) { return i.id !== activeId; }));
      if (!detailsModal.classList.contains("open")) showToast("Image deleted.");
      detailsModal.classList.remove("open");
      hideContextMenu();
    }
  });

  document.addEventListener("click", hideContextMenu);
  document.addEventListener("scroll", hideContextMenu, true);
  document.addEventListener("keydown", function (e) {
    if (e.key === "Escape") { hideContextMenu(); detailsModal.classList.remove("open"); }
  });
  detailsModal.addEventListener("click", function (e) {
    if (e.target === detailsModal) detailsModal.classList.remove("open");
  });
  document.getElementById("detailsClose").addEventListener("click", function () {
    detailsModal.classList.remove("open");
  });
  document.getElementById("detailsDelete").addEventListener("click", function () {
    if (!activeId) return;
    var items = (loadItems() || []).filter(function (i) { return i.id !== activeId; });
    saveItems(items);
    detailsModal.classList.remove("open");
    showToast("Image deleted.");
  });
  searchInput.addEventListener("input", render);

  window.addEventListener("storage", function (e) {
    if (e.key === STORAGE_KEY) render();
  });

  /* Simulated upload */
  var uploadBtn = document.getElementById("uploadBtn");
  var uploadPanel = document.getElementById("uploadPanel");
  var fileInput = document.getElementById("fileInput");
  var upTitle = document.getElementById("upTitle");
  var upDesc = document.getElementById("upDesc");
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
    var title = upTitle.value.trim() ||
      (fileInput.files && fileInput.files[0] ? fileInput.files[0].name : "untitled.png");
    var items = loadItems() || [];
    items.unshift({
      id: "img-" + Date.now(),
      title: title,
      description: upDesc.value.trim() || "Uploaded via demo prototype.",
      author: "demo.user",
      sizeKb: Math.floor(Math.random() * 6000) + 200,
      createdAt: new Date().toISOString(),
      seed: Math.floor(Math.random() * 97),
      downloads: 0
    });
    setProgress(100, "Upload complete (simulated)");
    saveItems(items);
    setTimeout(function () {
      uploadPanel.hidden = true;
      setProgress(0, "Ready");
      upTitle.value = ""; upDesc.value = ""; fileInput.value = "";
    }, 600);
  }

  uploadBtn.addEventListener("click", function () { uploadPanel.hidden = !uploadPanel.hidden; });
  fileInput.addEventListener("change", function () {
    if (fileInput.files && fileInput.files[0] && !upTitle.value.trim()) {
      upTitle.value = fileInput.files[0].name.replace(/\.[^.]+$/, "");
    }
  });
  document.getElementById("startUpload").addEventListener("click", function () {
    if (uploadTimer) return;
    var pct = 0;
    uploadTimer = setInterval(function () {
      pct = Math.min(96, pct + Math.floor(Math.random() * 14) + 4);
      setProgress(pct, "Uploading... " + pct + "% (simulated)");
      if (pct >= 96) { clearInterval(uploadTimer); uploadTimer = null; setTimeout(finishUpload, 350); }
    }, 220);
  });
  document.getElementById("cancelUpload").addEventListener("click", function () {
    clearInterval(uploadTimer);
    uploadTimer = null;
    setProgress(0, "Cancelled");
    uploadPanel.hidden = true;
  });

  /* Seed from server */
  fetch("/api/images")
    .then(function (r) { if (!r.ok) throw new Error("bad"); return r.json(); })
    .then(function (data) {
      if (Array.isArray(data) && data.length && !localStorage.getItem(STORAGE_KEY)) {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
      }
      render();
    })
    .catch(function () {
      render();
      showToast("Server data unavailable; using local demo data.");
    });
})();
