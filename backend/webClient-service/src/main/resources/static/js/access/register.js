const form = document.querySelector('[data-register]');

const INVALID = 'is-invalid';
const SELECTED = 'is-selected';
const humanoWrap = form.querySelector('[data-humano-wrap]');
const juridicoWrap = form.querySelector('[data-juridico-wrap]');

const tipoActual = () => {
    const checked = form.querySelector('input[name="tipo"]:checked');
    return checked ? checked.value : null;
};

const radios = form.querySelectorAll('input[name="tipo"]');

const markInvalid = (el, invalid) => {
    const field = el && el.closest('.form-field');
    if (field) field.classList.toggle(INVALID, invalid);
};

const syncTipo = () => {
    if (humanoWrap)     humanoWrap.hidden = !(tipoActual() === 'humano');
    if (juridicoWrap) juridicoWrap.hidden = !(tipoActual() === 'juridico');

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


const scrollKey = 'scroll';
window.addEventListener('load', () => {
    const scrollPosition = sessionStorage.getItem(scrollKey);

    if (scrollPosition !== null) {
        window.scrollTo(0, Number(scrollPosition));
        sessionStorage.removeItem(scrollKey);
    }
});
document.querySelectorAll('form')
    .forEach(form => {
    form.addEventListener('submit', () => {
        sessionStorage.setItem(scrollKey, window.scrollY);
    });
});