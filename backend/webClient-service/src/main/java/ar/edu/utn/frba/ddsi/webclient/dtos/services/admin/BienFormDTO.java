package ar.edu.utn.frba.ddsi.webclient.dtos.services.admin;

import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

public record BienFormDTO(
        Long subCategoriaId,
        String descripcion,
        Double cantidad,
        Double pesoKG,
        Double volumenM3,
        String estadoUso,
        LocalDate vencimiento,
        MultipartFile foto
) {
}
