package ar.edu.utn.frba.ddsi.webclient.dtos.services.admin;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record CrearDonanteDTO(
        String tipoDonante,
        String documento,
        String email,
        String contrasena,
        String direccion,
        String nombre,
        String apellido,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaNacimiento,
        String genero,
        String razonSocial,
        String tipoOrganizacion,
        String rubro
) {}
