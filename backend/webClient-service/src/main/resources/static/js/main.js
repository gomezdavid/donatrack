(function () {
  "use strict";

  // ── Password visibility toggles ───────────────────────────
  document.querySelectorAll("[data-password-toggle]").forEach(function (button) {
    button.addEventListener("click", function () {
      var wrapper = button.closest(".password-wrapper");
      var input = wrapper ? wrapper.querySelector(".form-input") : null;
      if (!input) return;

      var show = input.type === "password";
      input.type = show ? "text" : "password";
      button.setAttribute("aria-label", show ? "Ocultar contraseña" : "Mostrar contraseña");

      var eye = button.querySelector('[data-icon="eye"]');
      var eyeOff = button.querySelector('[data-icon="eye-off"]');
      if (eye && eyeOff) {
        eye.hidden = show;
        eyeOff.hidden = !show;
      }
    });
  });

  // ── Login / Register view switching ───────────────────────
  var views = {
    login: document.getElementById("login-view"),
    register: document.getElementById("register-view"),
  };

  function showView(name) {
    Object.keys(views).forEach(function (key) {
      if (views[key]) views[key].hidden = key !== name;
    });
  }

  document.querySelectorAll("[data-show-view]").forEach(function (button) {
    button.addEventListener("click", function () {
      showView(button.getAttribute("data-show-view"));
    });
  });

  // ── Entity type toggle (Persona / Entidad) ────────────────
  var entityOptions = document.querySelectorAll("[data-entity-option]");

  function setEntityType(type) {
    entityOptions.forEach(function (option) {
      option.classList.toggle("active", option.getAttribute("data-entity-option") === type);
    });

    document.querySelectorAll("[data-label-persona]").forEach(function (el) {
      el.textContent = el.getAttribute("data-label-" + type);
    });

    document.querySelectorAll("[data-placeholder-persona]").forEach(function (el) {
      el.placeholder = el.getAttribute("data-placeholder-" + type);
    });

    var tipoInput = document.getElementById("tipoDonante");
    if (tipoInput) {
      tipoInput.value = (type === 'persona' ? 'HUMANO' : 'JURIDICO');
    }
  }

  entityOptions.forEach(function (option) {
    option.addEventListener("click", function () {
      setEntityType(option.getAttribute("data-entity-option"));
    });
  });

  // ── Mapa de donaciones entregadas ──────────────────────────
  var mapEl = document.getElementById("donations-map");
  if (mapEl && window.L) {
    var donations = [
      {
        lat: -34.6037,
        lng: -58.3816,
        tipo: "Alimentos",
        entidad: "Comedor Comunitario San José",
        lugar: "BsAs, Argentina",
        fecha: "15 Mar 2026",
        cantidad: "500 kg de alimentos",
      },
      {
        lat: -32.9468,
        lng: -60.6393,
        tipo: "Ropa de abrigo",
        entidad: "Hogar San Cayetano",
        lugar: "Rosario, Argentina",
        fecha: "12 Mar 2026",
        cantidad: "120 bolsas de ropa",
      },
      {
        lat: -31.4201,
        lng: -64.1888,
        tipo: "Útiles escolares",
        entidad: "Escuela N°42 Primavera",
        lugar: "Córdoba, Argentina",
        fecha: "8 Mar 2026",
        cantidad: "300 kits escolares",
      },
    ];

    var map = L.map(mapEl, { scrollWheelZoom: false }).setView([-35.5, -63], 4.3);

    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
      maxZoom: 18,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
    }).addTo(map);

    donations.forEach(function (d) {
      var marker = L.circleMarker([d.lat, d.lng], {
        radius: 9,
        color: "#5C8A2E",
        weight: 2,
        fillColor: "#7BAA44",
        fillOpacity: 0.9,
      }).addTo(map);

      marker.bindPopup(
        '<div class="map-popup">' +
          '<p class="donation-type">Donación de: ' + d.tipo + "</p>" +
          '<p class="donation-entity">' + d.entidad + "</p>" +
          '<div class="donation-meta"><span class="meta-item">' + d.lugar + '</span><span class="meta-item">' + d.fecha + "</span></div>" +
          '<p class="donation-cantidad">' + d.cantidad + "</p>" +
        "</div>"
      );
    });
  }

  // ── Mapa de entregas activas (Panel Donante — Inicio) ──────
  var activeMapEl = document.getElementById("active-deliveries-map");
  var activeMapDataEl = document.getElementById("active-deliveries-data");
  if (activeMapEl && activeMapDataEl && window.L) {
    var activeTrucks = [];
    try {
      activeTrucks = JSON.parse(activeMapDataEl.textContent || "[]");
    } catch (error) {
      console.error("No se pudieron leer los datos de entregas activas.", error);
    }

    var activeMap = L.map(activeMapEl, { scrollWheelZoom: false }).setView([-34.6037, -58.3816], 12);
    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
      maxZoom: 18,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
    }).addTo(activeMap);

    var activeTruckIcon = L.divIcon({
      className: "",
      html:
        '<div style="width:2rem;height:2rem;border-radius:9999px;background:#5C8A2E;' +
        'display:flex;align-items:center;justify-content:center;box-shadow:0 1px 4px rgba(0,0,0,0.25);color:white;font-size:18px">🚚</div>',
      iconSize: [32, 32],
      iconAnchor: [16, 16],
    });
    var activeMarkers = [];

    // la fecha puede venir como texto ISO o como arreglo [anio, mes, dia, hora, min, seg]
    var formatearFechaCamion = function (valor) {
      if (valor == null) return null;
      var fecha = Array.isArray(valor)
        ? new Date(valor[0], (valor[1] || 1) - 1, valor[2] || 1, valor[3] || 0, valor[4] || 0, valor[5] || 0)
        : new Date(valor);
      if (isNaN(fecha.getTime())) return String(valor);
      return fecha.toLocaleString("es-AR", { day: "numeric", month: "short", hour: "2-digit", minute: "2-digit" });
    };

    activeTrucks.forEach(function (truck) {
      if (truck.latitud == null || truck.longitud == null) return;
      var lat = Number(truck.latitud);
      var lng = Number(truck.longitud);
      if (!Number.isFinite(lat) || !Number.isFinite(lng) || lat < -90 || lat > 90 || lng < -180 || lng > 180) return;

      var popup = document.createElement("div");
      popup.className = "truck-popup";
      var title = document.createElement("h3");
      title.textContent = "Camión " + (truck.patente || "Sin patente");
      popup.appendChild(title);

      // ultima posicion reportada por el camion (requerimiento 9)
      var updated = document.createElement("p");
      updated.textContent = "Última actualización: " + (formatearFechaCamion(truck.timeStamp) || "sin datos");
      popup.appendChild(updated);

      var donations = Array.isArray(truck.pedidos) ? truck.pedidos : [];
      var summary = document.createElement("p");
      summary.textContent =
        donations.length + " entrega" + (donations.length === 1 ? "" : "s") +
        " activa" + (donations.length === 1 ? "" : "s");
      popup.appendChild(summary);

      if (donations.length > 0) {
        var list = document.createElement("ul");
        donations.forEach(function (donation) {
          var item = document.createElement("li");
          var category = donation.subCategoria && donation.subCategoria.descripcion
            ? donation.subCategoria.descripcion
            : "Donación";
          var unit = donation.subCategoria && donation.subCategoria.unidad
            ? donation.subCategoria.unidad
            : "";
          var quantity = donation.cantidad != null
            ? " · " + donation.cantidad + (unit ? " " + unit : "")
            : "";
          item.textContent = "Donación #" + (donation.id || "s/c") + " — " + category + quantity;
          list.appendChild(item);
        });
        popup.appendChild(list);
      }

      activeMarkers.push(
        L.marker([lat, lng], { icon: activeTruckIcon }).addTo(activeMap).bindPopup(popup)
      );
    });

    if (activeMarkers.length > 0) {
      activeMap.fitBounds(L.featureGroup(activeMarkers).getBounds(), { padding: [24, 24], maxZoom: 14 });
    } else {
      var emptyMessage = document.getElementById("active-deliveries-empty");
      if (emptyMessage) emptyMessage.hidden = false;
    }
    window.addEventListener("load", function () {
      activeMap.invalidateSize();
    });
  }

  // ── Filtros de donaciones (Panel Donante — Donaciones) ─────
  var donationsGrid = document.querySelector("[data-donations-grid]");
  if (donationsGrid) {
    var filterGroups = document.querySelectorAll("[data-filter-group]");
    var donationCards = donationsGrid.querySelectorAll(".gallery-item");

    filterGroups.forEach(function (group) {
      var isEstado = group.getAttribute("data-filter-group") === "estado";

      group.querySelectorAll(".filter-pill").forEach(function (pill) {
        pill.addEventListener("click", function () {
          if (isEstado) {
            group.querySelectorAll(".filter-pill").forEach(function (p) {
              p.classList.remove("active");
            });
            pill.classList.add("active");
          } else {
            pill.classList.toggle("active");
          }
          applyDonationFilters();
        });
      });
    });

    function applyDonationFilters() {
      var estadoPill = document.querySelector('[data-filter-group="estado"] .filter-pill.active');
      var estado = estadoPill ? estadoPill.getAttribute("data-filter-value") : "todos";

      var categorias = Array.prototype.map.call(
        document.querySelectorAll('[data-filter-group="categoria"] .filter-pill.active'),
        function (p) { return p.getAttribute("data-filter-value"); }
      );

      var subcategorias = Array.prototype.map.call(
        document.querySelectorAll('[data-filter-group="subcategoria"] .filter-pill.active'),
        function (p) { return p.getAttribute("data-filter-value"); }
      );

      donationCards.forEach(function (card) {
        var cardEstado = card.getAttribute("data-estado");
        var cardCategoria = card.getAttribute("data-categoria") || "";
        var cardSubcategoria = (card.getAttribute("data-subcategoria") || "").split(" ");

        var matchEstado = estado === "todos" || cardEstado === estado;
        var matchCategoria = categorias.length === 0 || categorias.indexOf(cardCategoria) !== -1;
        var matchSubcategoria =
          subcategorias.length === 0 ||
          subcategorias.some(function (s) { return cardSubcategoria.indexOf(s) !== -1; });

        card.hidden = !(matchEstado && matchCategoria && matchSubcategoria);
      });
    }
  }

  // View switching based on URL params
  var urlParams = new URLSearchParams(window.location.search);
  if (urlParams.get("error") === "register" || urlParams.get("view") === "register") {
    showView("register");
  }

  // ── Toast notifications (non-intrusive feedback) ──────────
  var toastRegion = document.getElementById("toast-region");

  function showToast(message, type) {
    if (!toastRegion) return;
    var toast = document.createElement("div");
    toast.className = "toast" + (type === "error" ? " toast-error" : " toast-success");
    toast.setAttribute("role", type === "error" ? "alert" : "status");

    var iconPath =
      type === "error"
        ? '<circle cx="12" cy="12" r="10"/><line x1="12" x2="12" y1="8" y2="12"/><line x1="12" x2="12.01" y1="16" y2="16"/>'
        : '<path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><path d="m9 11 3 3L22 4"/>';

    toast.innerHTML =
      '<svg class="toast-icon" xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">' +
      iconPath +
      "</svg><span>" + message + "</span>";

    toastRegion.appendChild(toast);
    window.setTimeout(function () {
      toast.style.opacity = "0";
      toast.style.transition = "opacity 0.2s ease";
      window.setTimeout(function () {
        toast.remove();
      }, 200);
    }, 4200);
  }

  window.DonaTrackToast = showToast;

  if (window.location.pathname === "/acceso/login" && urlParams.get("error") === "true") {
    showToast("Usuario o contraseña incorrectos.", "error");
    window.history.replaceState({}, document.title, window.location.pathname);
  }

  // ── Loading state helper (spinner for actions with latency) ──
  function withLoading(button, callback, delay) {
    if (!button) {
      callback();
      return;
    }
    button.classList.add("is-loading");
    button.disabled = true;
    window.setTimeout(function () {
      button.classList.remove("is-loading");
      button.disabled = false;
      callback();
    }, delay || 600);
  }

  // ── Mobile off-canvas sidebar ──────────────────────────────
  var sidebar = document.getElementById("dashboard-sidebar");
  var sidebarToggle = document.querySelector("[data-sidebar-toggle]");
  var sidebarClose = document.querySelector("[data-sidebar-close]");
  var sidebarOverlay = document.querySelector("[data-sidebar-overlay]");

  if (sidebar && sidebarToggle && sidebarOverlay) {
    function openSidebar() {
      sidebar.classList.add("open");
      sidebarOverlay.hidden = false;
      requestAnimationFrame(function () {
        sidebarOverlay.classList.add("visible");
      });
      sidebarToggle.setAttribute("aria-expanded", "true");
      var firstLink = sidebar.querySelector(".sidebar-link, .sidebar-close");
      if (firstLink) firstLink.focus();
      document.addEventListener("keydown", onSidebarKeydown);
    }

    function closeSidebar() {
      sidebar.classList.remove("open");
      sidebarOverlay.classList.remove("visible");
      sidebarToggle.setAttribute("aria-expanded", "false");
      window.setTimeout(function () {
        sidebarOverlay.hidden = true;
      }, 200);
      sidebarToggle.focus();
      document.removeEventListener("keydown", onSidebarKeydown);
    }

    function onSidebarKeydown(e) {
      if (e.key === "Escape") closeSidebar();
    }

    sidebarToggle.addEventListener("click", openSidebar);
    if (sidebarClose) sidebarClose.addEventListener("click", closeSidebar);
    sidebarOverlay.addEventListener("click", closeSidebar);
    sidebar.querySelectorAll(".sidebar-link").forEach(function (link) {
      link.addEventListener("click", closeSidebar);
    });
  }

  // ── Skeleton → content reveal (simulated async load) ──────
  document.querySelectorAll("[data-skeleton-for]").forEach(function (skeleton) {
    var targetSelector = skeleton.getAttribute("data-skeleton-for");
    var target = document.querySelector(targetSelector);
    if (!target) return;

    target.hidden = true;
    window.setTimeout(function () {
      skeleton.hidden = true;
      target.hidden = false;
    }, 550);
  });

  // ── Registrar Necesidad (form) ─────────────────────────────
  var necesidadForm = document.querySelector("[data-necesidad-form]");
  if (necesidadForm) {
    necesidadForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var categoria = necesidadForm.querySelector("#categoria");
      var descripcion = necesidadForm.querySelector("#descripcion");
      categoria.closest(".form-field").classList.remove("has-error");
      descripcion.closest(".form-field").classList.remove("has-error");

      if (!categoria.value) {
        categoria.closest(".form-field").classList.add("has-error");
        showToast("Seleccioná una categoría antes de registrar.", "error");
        categoria.focus();
        return;
      }
      if (!descripcion.value.trim()) {
        descripcion.closest(".form-field").classList.add("has-error");
        showToast("Agregá una descripción de la necesidad.", "error");
        descripcion.focus();
        return;
      }

      withLoading(necesidadForm.querySelector(".btn-primary"), function () {
        showToast("Necesidad registrada correctamente.", "success");
        necesidadForm.reset();
      });
    });
  }

  // ── Confirmar Donación (form) ──────────────────────────────
  var confirmarForm = document.querySelector("[data-confirmar-form]");
  if (confirmarForm) {
    var uploadInput = confirmarForm.querySelector("#foto-entrega");
    var uploadLabel = confirmarForm.querySelector("[data-upload-filename]");

    if (uploadInput && uploadLabel) {
      uploadInput.addEventListener("change", function () {
        uploadLabel.textContent = uploadInput.files.length
          ? uploadInput.files[0].name
          : "";
      });
    }

    confirmarForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var codigo = confirmarForm.querySelector("#codigo-donacion");
      codigo.closest(".form-field").classList.remove("has-error");

      if (!codigo.value.trim()) {
        codigo.closest(".form-field").classList.add("has-error");
        showToast("Ingresá el código de la donación.", "error");
        codigo.focus();
        return;
      }

      withLoading(confirmarForm.querySelector(".btn-primary"), function () {
        showToast("Recepción confirmada. ¡Gracias!", "success");
        confirmarForm.reset();
        if (uploadLabel) uploadLabel.textContent = "";
      });
    });
  }

  // ── Copy donation code buttons ─────────────────────────────
  document.querySelectorAll("[data-copy-code]").forEach(function (button) {
    button.addEventListener("click", function () {
      var code = button.getAttribute("data-copy-code");
      if (navigator.clipboard) {
        navigator.clipboard.writeText(code).then(function () {
          showToast("Código " + code + " copiado.", "success");
        });
      }
    });
  });

  // ── Mapa de entregas por recibir (Panel Beneficiario) ──────
  var incomingMapEl = document.getElementById("incoming-deliveries-map");
  if (incomingMapEl && window.L) {
    var incoming = [
      {
        current: [-34.615, -58.42],
        destination: [-34.6395, -58.4592],
        tipo: "Ropa de abrigo",
        donante: "Juan García",
        actualizado: "Hace 8 min",
      },
      {
        current: [-34.63, -58.44],
        destination: [-34.6395, -58.4592],
        tipo: "Alimentos",
        donante: "Fundación Semillas",
        actualizado: "Hace 25 min",
      },
    ];

    var incomingTruckIcon = L.divIcon({
      className: "truck-marker",
      html:
        '<div style="width:2rem;height:2rem;border-radius:9999px;background:#5C8A2E;' +
        'display:flex;align-items:center;justify-content:center;box-shadow:0 1px 4px rgba(0,0,0,0.25);">' +
        '<svg xmlns="http://www.w3.org/2000/svg" width="15" height="15" viewBox="0 0 24 24" fill="none" ' +
        'stroke="#FFFFFF" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">' +
        '<path d="M14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11a1 1 0 0 0 1 1h2"/><path d="M15 18H9"/>' +
        '<path d="M19 18h2a1 1 0 0 0 1-1v-3.65a1 1 0 0 0-.22-.624l-3.48-4.35A1 1 0 0 0 17.52 8H14"/>' +
        '<circle cx="17" cy="18" r="2"/><circle cx="7" cy="18" r="2"/></svg></div>',
      iconSize: [32, 32],
      iconAnchor: [16, 16],
    });

    var incomingMap = L.map(incomingMapEl, { scrollWheelZoom: false }).setView([-34.63, -58.44], 12);

    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
      maxZoom: 18,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
    }).addTo(incomingMap);

    L.circleMarker(incoming[0].destination, {
      radius: 8,
      color: "#5C8A2E",
      weight: 2,
      fillColor: "#EEF4E6",
      fillOpacity: 1,
    })
      .addTo(incomingMap)
      .bindPopup('<div class="map-popup"><p class="donation-entity">Comedor Comunitario Lugano</p></div>');

    incoming.forEach(function (d) {
      L.polyline([d.current, d.destination], {
        color: "#7BAA44",
        weight: 3,
        dashArray: "6 8",
        opacity: 0.8,
      }).addTo(incomingMap);

      L.marker(d.current, { icon: incomingTruckIcon })
        .addTo(incomingMap)
        .bindPopup(
          '<div class="map-popup">' +
            '<p class="donation-type">Donación de: ' + d.tipo + "</p>" +
            '<p class="donation-entity">De ' + d.donante + "</p>" +
            '<p class="donation-cantidad">Última actualización: ' + d.actualizado + "</p>" +
          "</div>"
        );
    });
  }

  // ── Medios de contacto (perfil del donante y de la entidad) ─
  // el placeholder y el tipo del campo cambian segun el medio elegido
  var medioContacto = document.querySelector("[data-contacto-medio]");
  var valorContacto = document.querySelector("[data-contacto-valor]");
  if (medioContacto && valorContacto) {
    var ayudaContacto = {
      EMAIL: { tipo: "email", placeholder: "nombre@correo.com" },
      WHATSAPP: { tipo: "tel", placeholder: "+54 9 11 5555-6666" },
      SMS: { tipo: "tel", placeholder: "+54 9 11 5555-6666" }
    };
    var actualizarCampoContacto = function () {
      var ayuda = ayudaContacto[medioContacto.value] || ayudaContacto.EMAIL;
      valorContacto.type = ayuda.tipo;
      valorContacto.placeholder = ayuda.placeholder;
    };
    medioContacto.addEventListener("change", actualizarCampoContacto);
    actualizarCampoContacto();
  }

  document.querySelectorAll('.alert-container .alert').forEach(function (el) {
    el.addEventListener('click', function () {
      el.style.transition = 'opacity .3s, transform .3s';
      el.style.opacity = '0';
      el.style.transform = 'translateY(12px)';
      setTimeout(function () { el.remove(); }, 300);
    });
  });

})();
