package ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica;

public record EntregaResponse(
        Long id,
        String deliveryCode,

        String direccion,
        Double latitud,
        Double longitud,

        Double pesoKg,
        Double volumenM3,
        Double cantidad,

        String estado,
        CamionResponse camionResponsable,
        String motivoNoRecibida
){
	public Long camionId() {
		return camionResponsable.id();
	}
}
