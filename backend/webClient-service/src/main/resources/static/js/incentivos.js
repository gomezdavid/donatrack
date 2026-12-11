// Vuelve a pedir el bloque de misiones e insignias cada unos segundos, asi el avance
// se ve sin recargar la pagina. Mismo esquema que el polling del mapa (mapa.js).
(function () {
    const INTERVALO = 5000;

    const contenedor = document.getElementById('incentivos-contenido');
    if (!contenedor || !contenedor.dataset.url) return;

    const url = contenedor.dataset.url;
    const programar = () => setTimeout(actualizar, INTERVALO);

    async function actualizar() {
        if (document.hidden) return programar();

        try {
            const res = await fetch(url, { headers: { Accept: 'text/html' } });

            // sesion vencida (401 o redireccion al login): se detiene
            if (res.status === 401 || res.status === 403 || res.redirected) return;
            if (!res.ok) throw new Error(`HTTP ${res.status}`);

            const doc = new DOMParser().parseFromString(await res.text(), 'text/html');
            const nuevo = doc.getElementById('incentivos-contenido');

            if (nuevo && nuevo.innerHTML !== contenedor.innerHTML) {
                contenedor.innerHTML = nuevo.innerHTML;
            }
        } catch (e) {
            // incentivos caido o sin red: queda lo que ya estaba y se reintenta
            console.warn('No se pudieron actualizar los incentivos', e);
        }

        programar();
    }

    programar();
})();
