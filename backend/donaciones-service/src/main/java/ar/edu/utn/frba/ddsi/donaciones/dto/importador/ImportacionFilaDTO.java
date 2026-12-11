package ar.edu.utn.frba.ddsi.donaciones.dto.importador;

public record ImportacionFilaDTO(
        int indice,
        String tipoPersona,
        String tipoDoc,
        String documento,
        String nombreRazonSocial,
        String email,
        String telefono,
        String estado
) {}
