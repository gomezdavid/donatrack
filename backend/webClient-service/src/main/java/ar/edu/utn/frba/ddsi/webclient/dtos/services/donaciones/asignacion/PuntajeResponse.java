package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion;

public record PuntajeResponse(
    Long necesidadId,
    Long pedidoId,
    String necesidadDescripcion,
    String beneficiarioNombre,
    double puntaje
){}
