// mis necesidades (listado y detalle) y donaciones asignadas de la entidad.
// el copiar codigo ya lo resuelve main.js
(() => {
  'use strict';

  // "volver": si venis del listado, history.back() conserva los filtros y la pagina
  const volver = document.querySelector('[data-back]');
  if (volver) {
    volver.addEventListener('click', (e) => {
      let vieneDelListado = false;
      try {
        const anterior = new URL(document.referrer);
        vieneDelListado = anterior.origin === window.location.origin
          && anterior.pathname.startsWith('/beneficiario/mis-necesidades');
      } catch {
        vieneDelListado = false;
      }
      if (vieneDelListado && window.history.length > 1) {
        e.preventDefault();
        window.history.back();
      }
    });
  }

  // cantidades con separador de miles: 1500 -> 1.500
  const nf = new Intl.NumberFormat('es-AR', { maximumFractionDigits: 2 });
  document.querySelectorAll('[data-number]').forEach((el) => {
    const n = Number(el.textContent);
    if (Number.isFinite(n)) el.textContent = nf.format(n);
  });
})();
