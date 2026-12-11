package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.importador.ImportacionFilaDTO;

import java.util.List;

public record ResultadoImportacionDTO(
        int creados,
        int actualizados,
        // filas que ya no hay que volver a mandar (si se corto a la mitad quedan afuera las que faltan)
        List<ImportacionFilaDTO> importadas,
        boolean completa
) {
}
