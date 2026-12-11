// Parametros del matchmaking: muestra la suma de a1 + a2 + a3 mientras se escribe y no deja
// mandar el formulario si no da 1 (donaciones lo valida igual, esto es para avisar antes)
(function () {
    var form = document.getElementById('matchmaking-form');
    if (!form) return;

    var TOLERANCIA = 0.001;
    var pesos = ['pesoTextual', 'pesoVolumen', 'pesoTipo'].map(function (nombre) {
        return form.elements[nombre];
    });
    var suma = document.getElementById('suma-pesos');

    function total() {
        return pesos.reduce(function (acc, input) {
            var valor = parseFloat(input.value);
            return acc + (isNaN(valor) ? 0 : valor);
        }, 0);
    }

    function sumaValida() {
        return Math.abs(total() - 1) <= TOLERANCIA;
    }

    function actualizar() {
        var ok = sumaValida();
        suma.textContent = 'Suma de los pesos: ' + total().toFixed(2) + (ok ? ' ✓' : ' (tiene que dar 1)');
        suma.style.color = ok ? '' : '#c43a26';
    }

    pesos.forEach(function (input) { input.addEventListener('input', actualizar); });

    var restaurar = form.querySelector('[data-restaurar]');
    if (restaurar) {
        restaurar.addEventListener('click', function () {
            form.elements.pesoTextual.value = restaurar.dataset.pesoTextual;
            form.elements.pesoVolumen.value = restaurar.dataset.pesoVolumen;
            form.elements.pesoTipo.value = restaurar.dataset.pesoTipo;
            form.elements.factorSuavizado.value = restaurar.dataset.factorSuavizado;
            actualizar();
        });
    }

    form.addEventListener('submit', function (evento) {
        if (sumaValida()) return;
        evento.preventDefault();
        actualizar();
        pesos[0].focus();
    });

    actualizar();
})();
