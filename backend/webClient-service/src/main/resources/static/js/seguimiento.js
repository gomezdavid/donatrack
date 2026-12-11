// dashboard de seguimiento: posicion de cada camion, su ruta con las paradas y el avance.
// se pide el json al cargar y despues cada INTERVALO para moverlos sin recargar la pagina
(function () {
    const INTERVALO = 10000;
    const CENTRO_DEFECTO = [-34.6037, -58.3816];
    const COLORES_PARADA = {
        'Entregada': '#2e7d32',
        'No recibida': '#c62828'
    };
    const COLOR_PENDIENTE = '#ef6c00';

    const raiz = document.querySelector('[data-seguimiento]');
    if (!raiz || typeof L === 'undefined') return;

    const estado = raiz.querySelector('[data-seguimiento-estado]');
    const url = raiz.dataset.url;

    const formatoFecha = new Intl.DateTimeFormat('es-AR', {
        day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit', second: '2-digit', hourCycle: 'h23'
    });
    const formatoHora = new Intl.DateTimeFormat('es-AR', { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' });

    const map = L.map('seguimiento-map').setView(CENTRO_DEFECTO, 11);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '&copy; OpenStreetMap contributors'
    }).addTo(map);

    const capaRutas = L.layerGroup().addTo(map);
    const marcadores = new Map(); // id del camion -> marker
    let encuadrado = false;

    const iconoCamion = L.divIcon({
        className: '',
        html: '<div class="truck-marker" aria-hidden="true">🚚</div>',
        iconSize: [42, 42],
        iconAnchor: [21, 21],
        popupAnchor: [0, -22]
    });

    function fecha(valor, formato = formatoFecha) {
        return valor ? formato.format(new Date(valor)) : null;
    }

    function velocidad(v) {
        return v == null ? 'Sin datos' : `${Math.round(v)} km/h`;
    }

    function textoAvance(ruta) {
        const base = `${ruta.paradasVisitadas} de ${ruta.paradasTotales} paradas`;
        return ruta.proximaParada != null ? `${base} · próxima: ${ruta.proximaParada}` : base;
    }

    // el contenido se arma con textContent: direcciones y patentes vienen de la base
    function parrafo(texto) {
        const p = document.createElement('p');
        p.textContent = texto;
        return p;
    }

    function popupCamion(c) {
        const div = document.createElement('div');
        div.className = 'truck-popup seguimiento-popup';

        const titulo = document.createElement('h3');
        titulo.textContent = `Camión ${c.patente ?? ''}`;
        div.appendChild(titulo);

        div.appendChild(parrafo(`Estado: ${c.estado}`));
        div.appendChild(parrafo(`Velocidad: ${velocidad(c.velocidad)}`));
        div.appendChild(parrafo(`Última actualización: ${fecha(c.ultimaActualizacion) ?? 'sin datos'}`));

        if (c.ruta) {
            div.appendChild(parrafo(`Ruta #${c.ruta.id} · ${c.ruta.estado}`));
            div.appendChild(parrafo(`Avance: ${c.ruta.avance}% (${textoAvance(c.ruta)})`));
            const fin = fecha(c.ruta.finEstimado, formatoHora);
            if (fin) div.appendChild(parrafo(`Fin estimado: ${fin}`));
        } else {
            div.appendChild(parrafo('Sin ruta asignada'));
        }
        return div;
    }

    function dibujarRuta(c) {
        const paradas = (c.ruta?.paradas ?? []).filter(p => p.latitud != null && p.longitud != null);
        if (paradas.length === 0) return;

        // la ruta arranca donde esta el camion (si ya salio) y sigue el orden de las paradas
        const linea = paradas.map(p => [p.latitud, p.longitud]);
        const enCurso = c.ruta.estado === 'En curso';
        if (enCurso && c.latitud != null && c.longitud != null) linea.unshift([c.latitud, c.longitud]);

        if (linea.length > 1) {
            L.polyline(linea, {
                color: '#4E7A25',
                weight: 3,
                opacity: 0.7,
                dashArray: enCurso ? null : '6 8'
            }).addTo(capaRutas);
        }

        paradas.forEach(p => {
            const proxima = p.orden === c.ruta.proximaParada;
            const llegada = fecha(p.llegadaEstimada, formatoHora);
            // el tooltip recibe un nodo y no un string para que la direccion no se lea como html
            const detalle = document.createElement('span');
            detalle.textContent = `${c.patente} · parada ${p.orden}: ${p.direccion ?? 'sin dirección'} (${p.estado}`
                + (llegada ? `, llegada estimada ${llegada})` : ')');

            L.circleMarker([p.latitud, p.longitud], {
                radius: proxima ? 9 : 6,
                color: '#fff',
                weight: 2,
                fillColor: COLORES_PARADA[p.estado] ?? COLOR_PENDIENTE,
                fillOpacity: 1
            })
                .bindTooltip(detalle, { direction: 'top' })
                .addTo(capaRutas);
        });
    }

    function ubicarCamion(c) {
        if (c.latitud == null || c.longitud == null) return null;
        const posicion = [c.latitud, c.longitud];
        const id = String(c.id);

        let marker = marcadores.get(id);
        if (!marker) {
            marker = L.marker(posicion, { icon: iconoCamion, title: `Camión ${c.patente}` }).addTo(map);
            marker.bindPopup(popupCamion(c));
            marcadores.set(id, marker);
        } else {
            marker.setLatLng(posicion);
            marker.setPopupContent(popupCamion(c));
        }
        return posicion;
    }

    function actualizarFila(c) {
        const fila = raiz.querySelector(`tr[data-camion-id="${c.id}"]`);
        if (!fila) return;

        const celda = col => fila.querySelector(`[data-col="${col}"]`);
        celda('estado').textContent = c.estado;
        celda('velocidad').textContent = velocidad(c.velocidad);
        celda('actualizacion').textContent = fecha(c.ultimaActualizacion) ?? 'Todavía no informó su posición';
        celda('ruta').textContent = c.ruta ? `Ruta #${c.ruta.id} · ${c.ruta.estado}` : 'Sin ruta asignada';

        const avance = celda('avance');
        avance.replaceChildren();
        if (!c.ruta) {
            avance.textContent = '—';
            return;
        }
        const barra = document.createElement('progress');
        barra.max = 100;
        barra.value = c.ruta.avance;
        barra.setAttribute('aria-label', `Avance de la ruta: ${c.ruta.avance}%`);
        const detalle = document.createElement('span');
        detalle.className = 'seguimiento-avance';
        detalle.textContent = textoAvance(c.ruta);
        avance.append(barra, detalle);
    }

    function dibujar(camiones) {
        capaRutas.clearLayers();
        const vistos = new Set();
        const puntos = [];

        camiones.forEach(c => {
            dibujarRuta(c);
            const posicion = ubicarCamion(c);
            if (posicion) {
                puntos.push(posicion);
                vistos.add(String(c.id));
            }
            actualizarFila(c);
        });

        // si un camion se dio de baja o perdio la posicion se saca del mapa
        marcadores.forEach((marker, id) => {
            if (!vistos.has(id)) {
                map.removeLayer(marker);
                marcadores.delete(id);
            }
        });

        if (!encuadrado && puntos.length > 0) {
            if (puntos.length === 1) map.setView(puntos[0], 14);
            else map.fitBounds(L.latLngBounds(puntos), { padding: [40, 40], maxZoom: 15 });
            encuadrado = true;
        }
    }

    function avisar(texto, conError = false) {
        if (!estado) return;
        estado.textContent = texto;
        estado.classList.toggle('con-error', conError);
    }

    const programar = () => setTimeout(actualizar, INTERVALO);

    async function actualizar() {
        if (document.hidden) return programar();

        try {
            const res = await fetch(url, { headers: { Accept: 'application/json' } });
            // con la sesion vencida el servidor redirige al login: se deja de consultar
            if (res.redirected || res.status === 401 || res.status === 403) {
                avisar('La sesión venció: volvé a ingresar para seguir viendo los camiones', true);
                return;
            }
            if (!res.ok) throw new Error(`HTTP ${res.status}`);

            dibujar(await res.json());
            avisar(`Actualizado a las ${formatoFecha.format(new Date())} · se refresca cada ${INTERVALO / 1000} segundos`);
        } catch (e) {
            console.warn('No se pudo actualizar el seguimiento', e);
            avisar('No se pudo actualizar, se reintenta en unos segundos', true);
        }

        programar();
    }

    raiz.addEventListener('click', e => {
        const boton = e.target.closest('[data-enfocar]');
        if (!boton) return;

        const id = boton.closest('tr')?.dataset.camionId;
        const marker = marcadores.get(id);
        if (!marker) {
            avisar('Ese camión todavía no informó su posición', true);
            return;
        }
        map.getContainer().scrollIntoView({ behavior: 'smooth', block: 'center' });
        map.setView(marker.getLatLng(), 15);
        marker.openPopup();
    });

    window.addEventListener('load', () => map.invalidateSize());
    actualizar();
})();
