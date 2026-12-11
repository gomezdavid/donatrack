package ar.edu.utn.frba.ddsi.webclient.utils;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

// los servicios cortan las paginas (logistica y beneficiarios en 50): para los mapas hay que
// recorrerlas todas, si no se pierden marcadores en silencio
public final class Paginas {
	// tope de seguridad por si un servicio devuelve mal el total de paginas
	static final int MAX_PAGINAS = 200;

	private Paginas() {}

	public static <T> List<T> todas(IntFunction<Pagina<T>> pedirPagina) {
		List<T> todos = new ArrayList<>();
		int numero = 0;
		Pagina<T> actual;
		do {
			actual = pedirPagina.apply(numero++);
			if (actual == null || actual.elementos() == null) break;
			todos.addAll(actual.elementos());
		} while (numero < actual.totalPag() && numero < MAX_PAGINAS && !actual.elementos().isEmpty());
		return todos;
	}

	// para pasar listas largas de ids por query string sin armar urls gigantes
	public static <T> List<List<T>> enLotes(List<T> elementos, int tamanio) {
		List<List<T>> lotes = new ArrayList<>();
		for (int i = 0; i < elementos.size(); i += tamanio)
			lotes.add(elementos.subList(i, Math.min(i + tamanio, elementos.size())));
		return lotes;
	}
}
