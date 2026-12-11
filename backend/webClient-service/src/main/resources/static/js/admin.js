(function () {
  "use strict";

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

  // ── Donor list: page size submit ─────────────────────────
  var pageSizeSelect = document.getElementById("page-size");
  if (pageSizeSelect) {
    pageSizeSelect.addEventListener("change", function () {
      pageSizeSelect.form.submit();
    });
  }

  // ── Asignar: filtro por algoritmo ─────────────────────────
  var algoritmoFilter = document.getElementById("algoritmo-filter");
  if (algoritmoFilter) {
    algoritmoFilter.addEventListener("change", function () {
      algoritmoFilter.form.submit();
    });
  }

  // ── Metricas: ranking por mes ──────────────────────────────
  var mesSelect = document.getElementById("mes-select");
  if (mesSelect) {
    mesSelect.addEventListener("change", function () {
      mesSelect.form.submit();
    });
  }

  // ── Status selects (deposito / filtros) ───────────────────
  function applyStatusStyle(select) {
    var wrapper = select.closest("td");
    if (!wrapper) return;
    var value = (select.value || "").toLowerCase();
    select.style.color =
      value === "vencido"
        ? "#C43A26"
        : value === "mantenimiento"
        ? "#B4790C"
        : value === "en-uso"
        ? "#B4790C"
        : "var(--primary)";
  }

  // ── Deposito: cambio de estado (requiere razon) ───────────
  document.querySelectorAll("[data-estado-select]").forEach(function (select) {
    applyStatusStyle(select);
    select.setAttribute("data-original", select.value);
    select.addEventListener("change", function () {
      applyStatusStyle(select);
      var razon = window.prompt("Razón del cambio de estado:");
      if (razon === null || !razon.trim()) {
        select.value = select.getAttribute("data-original");
        applyStatusStyle(select);
        return;
      }
      var form = select.closest("form");
      var razonInput = form && form.querySelector('input[name="razon"]');
      if (form && razonInput) {
        razonInput.value = razon.trim();
        form.submit();
      }
    });
  });

  // ── Administrar camiones: alta / edición / eliminación ──────
  var camionForm = document.getElementById("camion-form");
  var camionFormTitle = document.getElementById("camion-form-title");
  var camionFormToggle = document.getElementById("camion-form-toggle");
  var camionSubmitLabel = document.getElementById("camion-submit-label");
  var camionesBody = document.getElementById("camiones-table-body");

  if (camionForm && camionesBody) {
    var camionUsuario = camionForm.querySelector('[name="usuarioId"]');
    var camionPatente = camionForm.querySelector('[name="patente"]');
    var camionVolumen = camionForm.querySelector('[name="capacidadDeVolumen"]');
    var camionAltura = camionForm.querySelector('[name="altura"]');
    var camionCarga = camionForm.querySelector('[name="capacidadDeCarga"]');

    function modoAlta() {
      camionForm.setAttribute("action", camionForm.getAttribute("data-action-crear"));
      camionForm.reset();
      if (camionUsuario) camionUsuario.readOnly = false;
      if (camionPatente) camionPatente.readOnly = false;
      if (camionFormTitle) camionFormTitle.textContent = "Nuevo camión";
      if (camionSubmitLabel) camionSubmitLabel.textContent = "Agregar camión";
      if (camionFormToggle) camionFormToggle.style.display = "none";
    }

    function modoEdicion(row) {
      camionForm.setAttribute("action", row.getAttribute("data-action-editar"));
      if (camionUsuario) {
        camionUsuario.value = row.getAttribute("data-usuario-id");
        camionUsuario.readOnly = true;
      }
      if (camionPatente) {
        camionPatente.value = row.getAttribute("data-patente");
        camionPatente.readOnly = true;
      }
      if (camionVolumen) camionVolumen.value = row.getAttribute("data-volumen");
      if (camionAltura) camionAltura.value = row.getAttribute("data-altura");
      if (camionCarga) camionCarga.value = row.getAttribute("data-carga");
      if (camionFormTitle) camionFormTitle.textContent = "Editar camión " + row.getAttribute("data-patente");
      if (camionSubmitLabel) camionSubmitLabel.textContent = "Guardar cambios";
      if (camionFormToggle) camionFormToggle.style.display = "";
      camionForm.scrollIntoView({ behavior: "smooth", block: "center" });
    }

    camionesBody.querySelectorAll("[data-camion-edit]").forEach(function (btn) {
      btn.addEventListener("click", function () {
        modoEdicion(btn.closest("tr"));
      });
    });

    camionesBody.querySelectorAll("[data-camion-delete-form]").forEach(function (form) {
      form.addEventListener("submit", function (event) {
        if (!window.confirm("¿Eliminar el camión " + form.getAttribute("data-patente") + "?")) {
          event.preventDefault();
        }
      });
    });

    if (camionFormToggle) camionFormToggle.addEventListener("click", modoAlta);

    modoAlta();
  }

  // ── Importar CSV: dropzone + file chip ──────────────────────
  var dropzone = document.getElementById("dropzone");
  var csvInput = document.getElementById("csv-input");
  var fileChip = document.getElementById("file-chip");
  var fileName = document.getElementById("file-name");
  var fileRemove = document.getElementById("file-remove");
  var importForm = document.getElementById("importar-form");

  function setFile(file) {
    if (!file || !csvInput) return;
    if (fileName) fileName.textContent = file.name;
    if (fileChip) fileChip.classList.add("visible");
    if (window.DataTransfer) {
      var dt = new DataTransfer();
      dt.items.add(file);
      csvInput.files = dt.files;
    }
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
    fileRemove.addEventListener("click", function (e) {
      e.stopPropagation();
      if (csvInput) csvInput.value = "";
      if (fileChip) fileChip.classList.remove("visible");
    });
  }

  if (importForm) {
    importForm.addEventListener("submit", function (e) {
      if (!csvInput || !csvInput.files || !csvInput.files[0]) {
        e.preventDefault();
        showToast("Elegí un archivo CSV primero");
      }
    });
  }

  // ── Importar CSV: selección de filas de la vista previa ─────
  var selectAllPage = document.getElementById("select-all-page");
  var rowSelects = document.querySelectorAll("#preview-form .row-select");

  function syncSelectAll() {
    if (!selectAllPage) return;
    selectAllPage.checked = rowSelects.length > 0 &&
      Array.prototype.every.call(rowSelects, function (cb) { return cb.checked; });
  }

  if (selectAllPage) {
    selectAllPage.addEventListener("change", function () {
      rowSelects.forEach(function (cb) {
        cb.checked = selectAllPage.checked;
      });
    });
  }

  rowSelects.forEach(function (cb) {
    cb.addEventListener("change", syncSelectAll);
  });

  // con un csv grande el registro tarda (va de a lotes de 500 filas),
  // asi que se evita que un doble click lo mande dos veces
  var previewForm = document.getElementById("preview-form");
  if (previewForm) {
    var enviandoImportacion = false;
    previewForm.addEventListener("submit", function (e) {
      if (enviandoImportacion) {
        e.preventDefault();
        showToast("Ya se está procesando, esperá un momento");
        return;
      }
      enviandoImportacion = true;
    });
    // si se vuelve con el boton atras la pagina sale del cache con el flag puesto
    window.addEventListener("pageshow", function () {
      enviandoImportacion = false;
    });
  }


  // ── Registrar donación: bienes dinámicos + preview imagen ──────
  var donacionForm = document.getElementById("donacion-form");
  if (donacionForm) {
    var bienesContainer = document.getElementById("bienes-container");
    var bienTemplate    = document.getElementById("bien-row-template");
    var addBienBtn      = document.getElementById("add-bien");
    var MAX_IMG_BYTES_D = 10 * 1024 * 1024;
    var subcategoriasPorCategoria = {};

    function reindexBienes() {
      var rows = bienesContainer.querySelectorAll("[data-bien-row]");
      Array.prototype.forEach.call(rows, function (row, i) {
        Array.prototype.forEach.call(row.querySelectorAll("[name^='bienes[']"), function (el) {
          el.name = el.name.replace(/^bienes\[\d+\]/, "bienes[" + i + "]");
        });
        var inputFile = row.querySelector("input[type=file]");
        var label     = row.querySelector("[data-dropzone]");
        if (inputFile && label) {
          var fid = "foto-" + i;
          inputFile.id = fid;
          label.setAttribute("for", fid);
        }
      });
    }

    function toggleCampo(field, visible) {
      if (!field) return;
      field.hidden = !visible;
      Array.prototype.forEach.call(field.querySelectorAll("input,select"), function (el) {
        el.disabled = !visible;
        el.required = visible;
        if (!visible) el.value = "";
      });
    }

    function aplicarAtributo(row) {
      var categoria = row.querySelector("[data-categoria]");
      var opt = categoria && categoria.options[categoria.selectedIndex];
      var atributo = (opt && opt.getAttribute("data-atributo")) || "NINGUNO";
      toggleCampo(row.querySelector("[data-field-estado]"),      atributo === "USO");
      toggleCampo(row.querySelector("[data-field-vencimiento]"), atributo === "VENCIMIENTO");
    }

    function filtrarSubcategorias(row) {
      var categoria = row.querySelector("[data-categoria]");
      var subcategoria = row.querySelector("[data-subcategoria]");
      if (!categoria || !subcategoria) return;

      var categoriaId = categoria.value;
      subcategoria.replaceChildren(new Option("Elegir subcategoría", ""));
      subcategoria.disabled = true;
      aplicarAtributo(row);
      if (!categoriaId) return;

      subcategoria.replaceChildren(new Option("Cargando subcategorías…", ""));
      if (!subcategoriasPorCategoria[categoriaId]) {
        subcategoriasPorCategoria[categoriaId] = fetch("/admin/categorias/" + encodeURIComponent(categoriaId) + "/subcategorias", {
          headers: { "Accept": "application/json" }
        }).then(function (response) {
          if (!response.ok) throw new Error("No se pudieron cargar las subcategorías.");
          return response.json();
        }).catch(function (error) {
          delete subcategoriasPorCategoria[categoriaId];
          throw error;
        });
      }

      subcategoriasPorCategoria[categoriaId].then(function (subcategorias) {
        if (categoria.value !== categoriaId) return;
        subcategoria.replaceChildren(new Option("Elegir subcategoría", ""));
        subcategorias.forEach(function (item) {
          subcategoria.add(new Option(item.descripcion, item.id));
        });
        subcategoria.disabled = false;
      }).catch(function () {
        if (categoria.value !== categoriaId) return;
        subcategoria.replaceChildren(new Option("Error al cargar subcategorías", ""));
      });
    }

    function bindImagen(row) {
      var input  = row.querySelector("input[type=file]");
      var zone   = row.querySelector("[data-dropzone]");
      var img    = row.querySelector("[data-upload-preview-img]");
      var remove = row.querySelector("[data-upload-remove]");
      var error  = row.querySelector("[data-file-error]");
      var url = null;
      function clear() {
        if (url) { URL.revokeObjectURL(url); url = null; }
        if (img) img.removeAttribute("src");
        if (zone) zone.classList.remove("has-file");
      }
      function fail(msg) {
        if (error) { error.textContent = msg; error.style.display = "block"; }
        if (input) input.value = "";
      }
      if (input) {
        input.addEventListener("change", function () {
          clear();
          if (error) error.style.display = "none";
          var f = input.files[0]; if (!f) return;
          if (!f.type.startsWith("image/")) return fail("El archivo no es una imagen.");
          if (f.size > MAX_IMG_BYTES_D)       return fail("La imagen supera 10 MB.");
          url = URL.createObjectURL(f);
          if (img) img.src = url;
          if (zone) zone.classList.add("has-file");
        });
      }
      if (remove) {
        remove.addEventListener("click", function (e) {
          e.preventDefault(); e.stopPropagation();
          if (input) input.value = "";
          if (error) error.style.display = "none";
          clear();
        });
      }
    }

    function bindRow(row) {
      var categoria = row.querySelector("[data-categoria]");
      var sel = row.querySelector("[data-subcategoria]");
      var vencimiento = row.querySelector("[data-vencimiento]");
      if (categoria) categoria.addEventListener("change", function () { filtrarSubcategorias(row); });
      if (sel) sel.addEventListener("change", function () { aplicarAtributo(row); });
      if (vencimiento) {
        var hoy = new Date();
        vencimiento.min = hoy.getFullYear() + "-" + String(hoy.getMonth() + 1).padStart(2, "0") + "-" + String(hoy.getDate()).padStart(2, "0");
      }
      var removeBtn = row.querySelector("[data-remove-bien]");
      if (removeBtn) removeBtn.addEventListener("click", function () {
        if (bienesContainer.querySelectorAll("[data-bien-row]").length > 1) {
          row.remove(); reindexBienes();
        }
      });
      bindImagen(row);
      filtrarSubcategorias(row);
    }

    function addBienRow() {
      var frag = bienTemplate.content.cloneNode(true);
      Array.prototype.forEach.call(frag.querySelectorAll("[name],[id],[for]"), function (el) {
        ["name","id","for"].forEach(function (attr) {
          if (el.hasAttribute(attr)) el.setAttribute(attr, el.getAttribute(attr).replace(/__i__/g, "0"));
        });
      });
      var row = frag.querySelector("[data-bien-row]");
      bienesContainer.appendChild(frag);
      if (row) bindRow(row);
      reindexBienes();
    }

    if (addBienBtn) addBienBtn.addEventListener("click", addBienRow);
    addBienRow();
  }
})();
