package ar.edu.utn.frba.ddsi.logistica.models.entities.mapper;

import ar.edu.utn.frba.ddsi.logistica.dto.seguimiento.ParadaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.seguimiento.PosicionResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.seguimiento.RutaSeguimientoResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.seguimiento.SeguimientoCamionResponse;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.UbicacionCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Destino;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Ruta;

import java.util.Comparator;

public class MapperSeguimiento {
    public static SeguimientoCamionResponse toResponse(Camion camion, UbicacionCamion ubicacion, Ruta ruta) {
        return new SeguimientoCamionResponse(
                MapperCamion.toResponse(camion),
                ubicacion != null ? toPosicion(ubicacion) : null,
                ruta != null ? toRuta(ruta) : null
        );
    }

    private static PosicionResponse toPosicion(UbicacionCamion ubicacion) {
        return new PosicionResponse(
                ubicacion.getLatitud(),
                ubicacion.getLongitud(),
                ubicacion.getVelocidad(),
                ubicacion.getTimestamp()
        );
    }

    private static RutaSeguimientoResponse toRuta(Ruta ruta) {
        return new RutaSeguimientoResponse(
                ruta.getId(),
                ruta.getEstado(),
                ruta.getHorarioEstimadoInicio(),
                ruta.getHorarioEstimadoFin(),
                ruta.getDistanciaTotalKm(),
                ruta.paradasVisitadas(),
                ruta.getDestinos().size(),
                ruta.proximaParada().map(Destino::getOrden).orElse(null),
                ruta.getDestinos().stream()
                        .sorted(Comparator.comparing(Destino::getOrden, Comparator.nullsLast(Comparator.<Integer>naturalOrder())))
                        .map(MapperSeguimiento::toParada)
                        .toList()
        );
    }

    private static ParadaResponse toParada(Destino destino) {
        Entrega entrega = destino.getEntrega();
        return new ParadaResponse(
                destino.getOrden(),
                entrega != null ? entrega.getId() : null,
                entrega != null ? entrega.getDireccion() : null,
                entrega != null ? entrega.getLatitud() : null,
                entrega != null ? entrega.getLongitud() : null,
                destino.getHorarioEstimadoLlegada(),
                entrega != null ? entrega.getEstado() : null
        );
    }
}
