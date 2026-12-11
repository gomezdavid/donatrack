package ar.edu.utn.frba.ddsi.webclient.utils;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaginasTest {

	@Test
	void todasRecorreHastaLaUltimaPagina() {
		List<Integer> pedidas = new ArrayList<>();

		List<String> todos = Paginas.todas(numero -> {
			pedidas.add(numero);
			return new Pagina<>(List.of("p" + numero + "a", "p" + numero + "b"), numero, 2, 3);
		});

		assertEquals(List.of(0, 1, 2), pedidas);
		assertEquals(List.of("p0a", "p0b", "p1a", "p1b", "p2a", "p2b"), todos);
	}

	@Test
	void todasCortaSiLlegaUnaPaginaVaciaAunqueElTotalDigaOtraCosa() {
		List<Integer> pedidas = new ArrayList<>();

		List<String> todos = Paginas.todas(numero -> {
			pedidas.add(numero);
			return new Pagina<>(numero == 0 ? List.of("unico") : List.<String>of(), numero, 50, 99);
		});

		assertEquals(List.of(0, 1), pedidas);
		assertEquals(List.of("unico"), todos);
	}

	@Test
	void todasNoSigueSiElServicioNoDevuelveNada() {
		assertEquals(List.of(), Paginas.<String>todas(numero -> null));
	}

	@Test
	void todasTieneUnTopeDePaginas() {
		List<Integer> todos = Paginas.todas(numero -> new Pagina<>(List.of(numero), numero, 1, Integer.MAX_VALUE));

		assertEquals(Paginas.MAX_PAGINAS, todos.size());
	}

	@Test
	void enLotesPartePorTamanioYDejaElRestoAlFinal() {
		List<List<Integer>> lotes = Paginas.enLotes(List.of(1, 2, 3, 4, 5), 2);

		assertEquals(List.of(List.of(1, 2), List.of(3, 4), List.of(5)), lotes);
		assertEquals(List.of(), Paginas.enLotes(List.of(), 50));
	}
}
