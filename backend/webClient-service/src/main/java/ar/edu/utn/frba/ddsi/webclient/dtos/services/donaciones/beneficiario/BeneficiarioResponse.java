package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario;


import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioResponse;

import java.util.List;

public record BeneficiarioResponse(
        Long   id,
        String tipoEntidad,
        String razon,
        DireccionDTO direccion,
        UsuarioResponse usuario
)
{
	public Double latitud(){
		return direccion.latitud();
	}

	public Double longitud(){
		return direccion.longitud();
	}

	public List<Object> pedidos() {
		return List.of();
	}
}
