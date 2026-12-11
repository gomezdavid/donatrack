package ar.edu.utn.frba.ddsi.commons.auth.dto;

import java.security.Principal;

public record UserAuthDTO(
		Long id,
		String username
) implements Principal {
	@Override
	public String getName() {
		return username;
	}
}
