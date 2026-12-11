package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin;

import java.util.List;

// filas ya formateadas (una celda por columna elegida) y la consulta que se mando, para mostrarla
public record ResultadoConsultaDTO(
        List<ColumnaConsultaDTO> columnas,
        List<List<String>> filas,
        int numeroPag,
        int tamanoPag,
        int totalPag,
        String consulta,
        String error
) {
}
