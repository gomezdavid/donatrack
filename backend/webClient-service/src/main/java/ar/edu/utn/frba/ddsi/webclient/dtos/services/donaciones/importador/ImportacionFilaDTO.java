package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.importador;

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
