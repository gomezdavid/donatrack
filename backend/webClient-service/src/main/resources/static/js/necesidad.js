/*
 * necesidad.js — RENDER LOGIC ONLY.
 * No fetch / no XHR: every server interaction is a normal form POST handled by the controller.
 *
 * What it does:
 *   1. Shows/hides the "cada cuántos días" field depending on the selected tipo.
 *   2. Marks the selected tipo option visually.
 *   3. Validates (visually) only when the final "Registrar necesidad" button is used,
 *      and blocks the submit if something is missing. The server validates again.
 *   4. Shows a loading state on the final button and prevents double submit.
 *   5. Formats quantities (50.0 -> 50, 1250.5 -> 1.250,5).
 *   6. Focus helpers (amount input, search box after filtering).
 */
(() => {
  'use strict';

  const form = document.querySelector('[data-registrar-necesidad]');
  if (!form) return;

  const INVALID = 'is-invalid';   // adjust to the class your CSS uses to show .form-error
  const SELECTED = 'is-selected'; // adjust to the class your CSS uses for the checked segmented option

  const diasWrap = form.querySelector('[data-dias-wrap]');
  const diasInput = diasWrap ? diasWrap.querySelector('input') : null;
  const descripcion = form.querySelector('[name="descripcion"]');
  const radios = form.querySelectorAll('input[name="tipo"]');
  const pedidosList = form.querySelector('[data-pedidos-list]');
  const pedidosError = form.querySelector('[data-pedidos-error]');

  const tipoActual = () => {
    const checked = form.querySelector('input[name="tipo"]:checked');
    return checked ? checked.value : null;
  };

  const markInvalid = (el, invalid) => {
    const field = el && el.closest('.form-field');
    if (field) field.classList.toggle(INVALID, invalid);
  };

  // 1 + 2 ───────────────────────────────────────────────
  const syncTipo = () => {
    if (diasWrap) diasWrap.hidden = tipoActual() !== 'recurrente';
    radios.forEach((r) => {
      const option = r.closest('.segmented-option');
      if (option) option.classList.toggle(SELECTED, r.checked);
    });
  };

  radios.forEach((r) => r.addEventListener('change', () => {
    syncTipo();
    markInvalid(r, false);
  }));
  syncTipo();

  // 3 ───────────────────────────────────────────────────
  const validate = () => {
    let ok = true;

    const descOk = !!descripcion && descripcion.value.trim() !== '';
    markInvalid(descripcion, !descOk);
    ok = ok && descOk;

    const tipo = tipoActual();
    markInvalid(radios[0], !tipo);
    ok = ok && !!tipo;

    if (tipo === 'recurrente') {
      const dias = diasInput ? Number(diasInput.value) : 0;
      const diasOk = Number.isInteger(dias) && dias >= 1;
      markInvalid(diasInput, !diasOk);
      ok = ok && diasOk;
    } else if (diasInput) {
      markInvalid(diasInput, false);
    }

    const hayPedidos = !!pedidosList && Number(pedidosList.dataset.count) > 0;
    if (pedidosError) pedidosError.hidden = hayPedidos;
    ok = ok && hayPedidos;

    return ok;
  };

  // clear the error of a field as soon as the user edits it
  form.addEventListener('input', (e) => markInvalid(e.target, false));

  // 4 ───────────────────────────────────────────────────
  let sending = false;

  form.addEventListener('submit', (e) => {
    const btn = e.submitter;
    if (!btn || !btn.hasAttribute('data-final')) return; // other buttons only save the draft

    if (sending) {
      e.preventDefault();
      return;
    }
    if (!validate()) {
      e.preventDefault();
      const first = form.querySelector('.' + INVALID + ' input, .' + INVALID + ' textarea');
      if (first) first.focus();
      return;
    }
    sending = true;
    btn.classList.add('is-loading');
    btn.setAttribute('aria-busy', 'true');
  });

  // coming back with the browser's back button must not leave the button stuck
  window.addEventListener('pageshow', () => {
    sending = false;
    const btn = form.querySelector('[data-final]');
    if (btn) {
      btn.classList.remove('is-loading');
      btn.removeAttribute('aria-busy');
    }
  });

  // 5 ───────────────────────────────────────────────────
  const nf = new Intl.NumberFormat('es-AR', { maximumFractionDigits: 2 });
  document.querySelectorAll('[data-number]').forEach((el) => {
    const n = Number(el.textContent);
    if (Number.isFinite(n)) el.textContent = nf.format(n);
  });

  // 6 ───────────────────────────────────────────────────
  const amount = document.querySelector('[data-autofocus]');
  if (amount) amount.focus();

  // after searching (?nombre=...), put the cursor at the end of the search box
  const search = document.querySelector('[data-autofocus-if-filtered]');
  if (search && search.value) {
    search.focus();
    const end = search.value.length;
    search.setSelectionRange(end, end);
  }


  document.addEventListener('click', async (e) => {
    const btn = e.target.closest('[data-copy-code]');
    if (!btn) return;

    const code = btn.dataset.copyCode;
    try {
      await navigator.clipboard.writeText(code);
    } catch {
      // Fallback si no hay Clipboard API
      const ta = document.createElement('textarea');
      ta.value = code;
      ta.style.position = 'fixed';
      ta.style.opacity = '0';
      document.body.appendChild(ta);
      ta.select();
      document.execCommand('copy');
      ta.remove();
    }

    const label = btn.querySelector('span');
    if (label) {
      const prev = label.textContent;
      label.textContent = '¡Copiado!';
      btn.classList.add('is-copied');
      setTimeout(() => {
        label.textContent = prev;
        btn.classList.remove('is-copied');
      }, 1500);
    }
  });

})();