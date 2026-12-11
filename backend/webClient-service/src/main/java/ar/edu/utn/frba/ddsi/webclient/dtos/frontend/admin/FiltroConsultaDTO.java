package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin;

import java.util.List;

// lo que llega del form de consultas, tal cual: el service lo valida contra el catalogo
public record FiltroConsultaDTO(
        String fuente,
        List<String> columnas,
        String estado,
        String fechaDesde,
        String fechaHasta,
        String texto,
        int page,
        int size
) {
}
