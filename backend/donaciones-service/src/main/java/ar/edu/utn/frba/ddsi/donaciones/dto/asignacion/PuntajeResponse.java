package ar.edu.utn.frba.ddsi.donaciones.dto.asignacion;

public record PuntajeResponse(
    Long necesidadId,
    Long pedidoId,
    String necesidadDescripcion,
    String beneficiarioNombre,
    double puntaje
){}
