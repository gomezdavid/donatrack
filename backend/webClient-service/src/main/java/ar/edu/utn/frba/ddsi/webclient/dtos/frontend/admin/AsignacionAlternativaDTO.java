package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin;

public record AsignacionAlternativaDTO(
        Long pedidoId,
        String beneficiario,
        String detalle,
        double puntaje
) {
}
