package ar.edu.utn.frba.ddsi.donaciones.services.clients;

// la api de georef no se pudo consultar (caida, sin respuesta a tiempo, error del lado de ellos).
// no es lo mismo que una direccion que no existe: ahi georef responde, pero sin resultados
public class GeorefNoDisponibleException extends RuntimeException {
	public GeorefNoDisponibleException(Throwable causa) {
		super("la api de georef no esta disponible: " + causa.getMessage(), causa);
	}
}
