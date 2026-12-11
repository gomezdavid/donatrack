(function () {
  "use strict";

  // ── Section / sidebar navigation ──────────────────────────
  var links = document.querySelectorAll(".sidebar-link[data-section]");
  var sections = document.querySelectorAll(".admin-section");
  var topbarTitle = document.getElementById("topbar-title");

  var titles = {
    registrar: "Panel de Administrador",
    depositos: "Inventario en Deposito",
    asignar: "Asignar Donacion",
    camiones: "Administrar camiones",
    metricas: "Metricas",
    importar: "Importar CSV",
  };

  function showSection(name) {
    sections.forEach(function (section) {
      section.hidden = section.id !== "section-" + name;
    });
    links.forEach(function (link) {
      link.classList.toggle("active", link.getAttribute("data-section") === name);
    });
    if (topbarTitle && titles[name]) topbarTitle.textContent = titles[name];

    var sidebar = document.getElementById("admin-sidebar");
    if (sidebar && window.innerWidth <= 860) sidebar.classList.remove("open");
  }

  links.forEach(function (link) {
    link.addEventListener("click", function () {
      showSection(link.getAttribute("data-section"));
    });
  });

  // ── Mobile sidebar toggle ──────────────────────────────────
  var sidebarToggle = document.getElementById("sidebar-toggle");
  var sidebar = document.getElementById("admin-sidebar");
  if (sidebarToggle && sidebar) {
    sidebarToggle.addEventListener("click", function () {
      sidebar.classList.toggle("open");
    });
  }

  // ── Toast helper ───────────────────────────────────────────
  var toast = document.getElementById("toast");
  var toastTimer;
  function showToast(message) {
    if (!toast) return;
    toast.textContent = message;
    toast.classList.add("show");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () {
      toast.classList.remove("show");
    }, 2200);
  }

  // ── Donor list: search + select ───────────────────────────
  var donorSearch = document.getElementById("donor-search");
  var donorList = document.getElementById("donor-list");
  var donanteInput = document.getElementById("donante-dni");

  if (donorSearch && donorList) {
    donorSearch.addEventListener("input", function () {
      var query = donorSearch.value.trim().toLowerCase();
      donorList.querySelectorAll("li").forEach(function (item) {
        var match = item.textContent.toLowerCase().indexOf(query) !== -1;
        item.style.display = match ? "" : "none";
      });
    });

    donorList.querySelectorAll("li").forEach(function (item) {
      item.addEventListener("click", function () {
        donorList.querySelectorAll("li").forEach(function (el) {
          el.classList.remove("active");
        });
        item.classList.add("active");
        if (donanteInput) donanteInput.value = item.getAttribute("data-donor") || item.textContent;
      });
    });
  }

  // ── Registrar donacion ─────────────────────────────────────
  var donacionForm = document.getElementById("donacion-form");
  if (donacionForm) {
    donacionForm.addEventListener("submit", function () {
      showToast("Donación registrada correctamente");
      donacionForm.reset();
      if (donanteInput) donanteInput.value = "";
    });
  }

  // ── Status selects (deposito / camiones) ───────────────────
  function applyStatusStyle(select) {
    var wrapper = select.closest("td");
    if (!wrapper) return;
    var value = select.value;
    select.style.color =
      value === "vencido"
        ? "#C43A26"
        : value === "mantenimiento"
        ? "#B4790C"
        : value === "en-uso"
        ? "#B4790C"
        : "var(--primary)";
  }

  document.querySelectorAll("[data-status-select]").forEach(function (select) {
    applyStatusStyle(select);
    select.addEventListener("change", function () {
      applyStatusStyle(select);
      showToast("Estado actualizado");
    });
  });

  // ── Ejecutar algoritmo de asignación ────────────────────────
  var runAlgorithmBtn = document.getElementById("run-algorithm");
  if (runAlgorithmBtn) {
    runAlgorithmBtn.addEventListener("click", function () {
      showToast("Algoritmo de asignación ejecutado");
    });
  }

  // ── Administrar camiones: agregar / editar / eliminar ───────
  var addCamionBtn = document.getElementById("add-camion");
  var camionesBody = document.getElementById("camiones-table-body");

  if (addCamionBtn && camionesBody) {
    addCamionBtn.addEventListener("click", function () {
      var patente = window.prompt("Patente del camión:");
      if (!patente) return;

      var nextId = camionesBody.querySelectorAll("tr").length + 1;
      var row = document.createElement("tr");
      row.setAttribute("data-id", String(nextId));
      row.innerHTML =
        "<td>" + nextId + "</td>" +
        "<td>" + patente + "</td>" +
        "<td>" +
        '<select class="status-select" data-status-select>' +
        '<option value="disponible" selected>Disponible</option>' +
        '<option value="en-uso">En uso</option>' +
        '<option value="mantenimiento">Mantenimiento</option>' +
        "</select>" +
        "</td>" +
        "<td>" +
        '<div class="row-actions">' +
        '<button class="action-link" type="button">Editar</button>' +
        '<button class="action-link danger" type="button">Eliminar</button>' +
        "</div>" +
        "</td>";
      camionesBody.appendChild(row);

      var newSelect = row.querySelector("[data-status-select]");
      applyStatusStyle(newSelect);
      newSelect.addEventListener("change", function () {
        applyStatusStyle(newSelect);
        showToast("Estado actualizado");
      });
      bindRowActions(row);
      showToast("Camión agregado");
    });
  }

  function bindRowActions(row) {
    var editBtn = row.querySelector(".action-link:not(.danger)");
    var deleteBtn = row.querySelector(".action-link.danger");
    if (editBtn) {
      editBtn.addEventListener("click", function () {
        var patenteCell = row.children[1];
        var current = patenteCell.textContent;
        var updated = window.prompt("Editar patente:", current);
        if (updated) {
          patenteCell.textContent = updated;
          showToast("Camión actualizado");
        }
      });
    }
    if (deleteBtn) {
      deleteBtn.addEventListener("click", function () {
        row.remove();
        showToast("Camión eliminado");
      });
    }
  }

  if (camionesBody) {
    camionesBody.querySelectorAll("tr").forEach(bindRowActions);
  }

  // ── Importar CSV: dropzone + file chip ──────────────────────
  var dropzone = document.getElementById("dropzone");
  var csvInput = document.getElementById("csv-input");
  var fileChip = document.getElementById("file-chip");
  var fileName = document.getElementById("file-name");
  var fileRemove = document.getElementById("file-remove");
  var uploadBtn = document.getElementById("upload-csv");

  function setFile(file) {
    if (!file) return;
    if (fileName) fileName.textContent = file.name;
    if (fileChip) fileChip.classList.add("visible");
  }

  if (dropzone && csvInput) {
    dropzone.addEventListener("click", function () {
      csvInput.click();
    });

    csvInput.addEventListener("change", function () {
      if (csvInput.files && csvInput.files[0]) setFile(csvInput.files[0]);
    });

    ["dragover", "dragenter"].forEach(function (evt) {
      dropzone.addEventListener(evt, function (e) {
        e.preventDefault();
        dropzone.classList.add("dragover");
      });
    });

    ["dragleave", "dragend"].forEach(function (evt) {
      dropzone.addEventListener(evt, function () {
        dropzone.classList.remove("dragover");
      });
    });

    dropzone.addEventListener("drop", function (e) {
      e.preventDefault();
      dropzone.classList.remove("dragover");
      var file = e.dataTransfer && e.dataTransfer.files ? e.dataTransfer.files[0] : null;
      if (file) setFile(file);
    });
  }

  if (fileRemove) {
    fileRemove.addEventListener("click", function () {
      if (csvInput) csvInput.value = "";
      if (fileChip) fileChip.classList.remove("visible");
    });
  }

  if (uploadBtn) {
    uploadBtn.addEventListener("click", function () {
      if (!fileChip || !fileChip.classList.contains("visible")) {
        showToast("Elegí un archivo CSV primero");
        return;
      }
      showToast("Archivo importado correctamente");
    });
  }
})();
