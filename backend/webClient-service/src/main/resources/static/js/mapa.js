(function () {
    const INTERVALO = 5000;
    const CENTRO_DEFECTO = [-34.6037, -58.3816];

    const formatoFecha = new Intl.DateTimeFormat('es-AR', {
        day: 'numeric',
        month: 'short',
        hour: '2-digit',
        minute: '2-digit',
        hourCycle: 'h23'
    });

    function crearIcono(clase, emoji) {
        return L.divIcon({
            className: '',
            html: `<div class="${clase}" aria-hidden="true">${emoji}</div>`,
            iconSize: [42, 42],
            iconAnchor: [21, 21],
            popupAnchor: [0, -22]
        });
    }

    function leerPosicion(latitud, longitud) {
        const lat = parseFloat(latitud);
        const lon = parseFloat(longitud);
        return Number.isNaN(lat) || Number.isNaN(lon) ? null : [lat, lon];
    }

    function textoVelocidad(velocidad) {
        return velocidad == null ? 'sin datos' : `${Math.round(velocidad)} km/h`;
    }

    // los botones de fotos viven dentro del popup: se enganchan al abrirlo para no depender
    // de que el click llegue hasta el documento
    function enlazarFotos(contenedor) {
        if (!window.FotosEntrega) return;
        contenedor.querySelectorAll('[data-fotos-url]').forEach(boton => {
            if (boton.dataset.enlazado) return;
            boton.dataset.enlazado = '1';
            boton.addEventListener('click', e => {
                e.preventDefault();
                e.stopPropagation();
                window.FotosEntrega.abrir(boton.dataset.fotosUrl, boton.dataset.fotosTitulo);
            });
        });
    }

    function iniciarMapa(raiz) {
        const map = L.map(raiz.querySelector('#map')).setView(CENTRO_DEFECTO, 12);

        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
            maxZoom: 19,
            attribution: '&copy; OpenStreetMap contributors'
        }).addTo(map);

        map.on('popupopen', e => enlazarFotos(e.popup.getElement()));

        const iconoCamion = crearIcono('truck-marker', '🚚');
        const iconoCasa   = crearIcono('home-marker', '🏠');

        // con muchas entidades las marcas se agrupan; si el plugin no cargo se ven sueltas
        const capaCasas = typeof L.markerClusterGroup === 'function'
            ? L.markerClusterGroup({ showCoverageOnHover: false, maxClusterRadius: 50 })
            : L.layerGroup();
        capaCasas.addTo(map);

        const camiones = new Map(); // id -> { patente, popup, item, marker }
        const todos = [];

        function ubicarCamion(camion, posicion) {
            if (camion.marker) {
                camion.marker.setLatLng(posicion);
                return;
            }

            camion.marker = L.marker(posicion, {
                icon: iconoCamion,
                title: `Camión ${camion.patente}`
            }).addTo(map);

            if (camion.popup) camion.marker.bindPopup(camion.popup);
        }

        raiz.querySelectorAll('[data-camion]').forEach(nodo => {
            const camion = {
                patente: nodo.dataset.patente ?? '',
                popup: nodo.querySelector('.truck-popup')?.cloneNode(true),
                item: raiz.querySelector(`[data-camion-item][data-id="${nodo.dataset.id}"]`),
                marker: null
            };
            camiones.set(nodo.dataset.id, camion);

            const posicion = leerPosicion(nodo.dataset.lat, nodo.dataset.lon);
            if (posicion) {
                ubicarCamion(camion, posicion);
                todos.push(camion.marker);
            }
        });

        raiz.querySelectorAll('[data-casa]').forEach(nodo => {
            const posicion = leerPosicion(nodo.dataset.lat, nodo.dataset.lon);
            if (!posicion) return;

            const info = nodo.querySelector('.truck-popup')?.cloneNode(true);
            const marker = L.marker(posicion, {
                icon: iconoCasa,
                title: info?.querySelector('h3')?.textContent ?? 'Entidad beneficiaria'
            });

            // popup al hacer clic (requerimiento 2), con scroll si recibio muchas donaciones
            if (info) marker.bindPopup(info, { maxWidth: 320, maxHeight: 300, autoPanPadding: [24, 24] });

            capaCasas.addLayer(marker);
            todos.push(marker);
        });

        if (todos.length === 1) {
            map.setView(todos[0].getLatLng(), 15);
        } else if (todos.length > 1) {
            map.fitBounds(L.featureGroup(todos).getBounds(), {
                padding: [40, 40],
                maxZoom: 15
            });
        }

        window.addEventListener('load', () => map.invalidateSize());

        // el json de posiciones trae "timestamp" (antes se leia "timeStamp" y nunca se actualizaba)
        function actualizarCamion({ id, latitud, longitud, velocidad, timestamp, timeStamp }) {
            const camion = camiones.get(String(id));
            const posicion = leerPosicion(latitud, longitud);
            if (!camion || !posicion) return;

            const momento = timestamp ?? timeStamp;
            const fecha = momento ? formatoFecha.format(new Date(momento)) : 'sin datos';

            [camion.popup, camion.item].forEach(nodo => {
                if (!nodo) return;
                const actualizado = nodo.querySelector('.truck-updated');
                if (actualizado) actualizado.textContent = `Última actualización: ${fecha}`;
                const vel = nodo.querySelector('.truck-speed');
                if (vel) {
                    vel.textContent = nodo === camion.popup
                        ? `Velocidad: ${textoVelocidad(velocidad)}`
                        : (velocidad == null ? 'Velocidad sin datos' : textoVelocidad(velocidad));
                }
            });

            ubicarCamion(camion, posicion);
        }

        const url = raiz.dataset.url;
        if (!url) return;

        const programar = () => setTimeout(actualizarPosiciones, INTERVALO);

        async function actualizarPosiciones() {
            if (document.hidden) return programar();

            try {
                const res = await fetch(url, { headers: { Accept: 'application/json' } });

                if (res.status === 401) return; // sesión vencida: se detiene
                if (!res.ok) throw new Error(`HTTP ${res.status}`);

                (await res.json()).forEach(actualizarCamion);
            } catch (e) {
                console.warn('No se pudieron actualizar las posiciones', e);
            }

            programar();
        }

        programar();
    }

    document.querySelectorAll('[data-mapa-camiones]').forEach(iniciarMapa);
})();
