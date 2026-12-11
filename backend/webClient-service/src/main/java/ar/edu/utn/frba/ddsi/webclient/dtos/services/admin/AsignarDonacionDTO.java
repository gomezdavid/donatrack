package ar.edu.utn.frba.ddsi.webclient.dtos.services.admin;

public record AsignarDonacionDTO(
        Long subDonacionId,
        Long pedidoId,
        Integer page,
        Integer size,
        String algoritmo
) {
}
