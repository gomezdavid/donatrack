package ar.edu.utn.frba.ddsi.webclient.dtos.services.admin;

import java.util.List;

public record CrearDonacionDTO(
        String donanteUsername,
        String representanteUsername,
        String descripcion,
        List<BienFormDTO> bienes
) {
}
