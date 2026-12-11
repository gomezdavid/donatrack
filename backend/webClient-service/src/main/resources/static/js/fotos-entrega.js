// visor de las fotos que subio la entidad al recibir una donacion.
// cualquier boton con data-fotos-url="/galeria/imagen/{id}/fotos" lo abre: primero se pide
// cuantas fotos hay y despues se muestra cada una desde {url}/{indice}
(function () {
    if (window.FotosEntrega) return; // la pagina puede incluir el script mas de una vez

    let dialogo = null;

    function crearDialogo() {
        if (dialogo) return dialogo;

        dialogo = document.createElement('dialog');
        dialogo.className = 'fotos-dialog';
        dialogo.setAttribute('aria-labelledby', 'fotos-dialog-titulo');
        dialogo.innerHTML = `
            <div class="fotos-dialog-header">
                <h2 id="fotos-dialog-titulo" class="fotos-dialog-title">Fotos de la entrega</h2>
                <button type="button" class="fotos-dialog-close" aria-label="Cerrar">&times;</button>
            </div>
            <p class="fotos-dialog-status" role="status"></p>
            <div class="fotos-dialog-grid"></div>`;

        dialogo.querySelector('.fotos-dialog-close').addEventListener('click', () => dialogo.close());
        // click afuera del contenido (sobre el fondo) tambien cierra
        dialogo.addEventListener('click', e => {
            if (e.target === dialogo) dialogo.close();
        });

        document.body.appendChild(dialogo);
        return dialogo;
    }

    async function abrir(url, titulo) {
        const d = crearDialogo();
        const estado = d.querySelector('.fotos-dialog-status');
        const grilla = d.querySelector('.fotos-dialog-grid');

        d.querySelector('.fotos-dialog-title').textContent = titulo || 'Fotos de la entrega';
        estado.textContent = 'Cargando fotos…';
        grilla.replaceChildren();

        if (typeof d.showModal === 'function') d.showModal();
        else d.setAttribute('open', '');

        try {
            const res = await fetch(url, { headers: { Accept: 'application/json' } });
            if (!res.ok) throw new Error(`HTTP ${res.status}`);

            const cantidad = Number((await res.json()).cantidad) || 0;
            if (cantidad === 0) {
                estado.textContent = 'Esta entrega todavía no tiene fotos.';
                return;
            }

            estado.textContent = cantidad === 1 ? '1 foto' : `${cantidad} fotos`;
            for (let i = 0; i < cantidad; i++) {
                const link = document.createElement('a');
                link.href = `${url}/${i}`;
                link.target = '_blank';
                link.rel = 'noopener';

                const img = document.createElement('img');
                img.src = `${url}/${i}`;
                img.alt = `Foto ${i + 1} de ${cantidad}`;
                img.loading = 'lazy';
                img.onerror = () => link.remove();

                link.appendChild(img);
                grilla.appendChild(link);
            }
        } catch (e) {
            console.warn('No se pudieron cargar las fotos', e);
            estado.textContent = 'No se pudieron cargar las fotos, probá de nuevo más tarde.';
        }
    }

    document.addEventListener('click', e => {
        const boton = e.target.closest('[data-fotos-url]');
        if (!boton) return;
        e.preventDefault();
        abrir(boton.dataset.fotosUrl, boton.dataset.fotosTitulo);
    });

    window.FotosEntrega = { abrir };
})();
