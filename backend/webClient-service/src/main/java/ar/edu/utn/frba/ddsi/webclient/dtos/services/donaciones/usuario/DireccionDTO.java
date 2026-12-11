package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario;

public record DireccionDTO(
        String direccion,
        Double latitud,
        Double longitud
) {
	public String nombre(){
		return direccion;
	}
}
