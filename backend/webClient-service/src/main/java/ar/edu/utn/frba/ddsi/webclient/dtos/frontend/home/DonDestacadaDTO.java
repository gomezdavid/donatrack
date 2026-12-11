package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.home;

import java.time.LocalDate;

public record DonDestacadaDTO(
	String tipo,
	String beneficiario,
	String descripcion,
	String ubicacion,
	LocalDate fecha
) {}
