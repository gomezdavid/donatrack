package ar.edu.utn.frba.ddsi.webclient.config;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.ForwardedHeaderFilter;

import static org.junit.jupiter.api.Assertions.assertEquals;

// detras del proxy de render la ip sale de X-Forwarded-For (server.forward-headers-strategy=framework,
// que es el ForwardedHeaderFilter) y el mapa de contadores no crece para siempre
class RateLimitFilterTest {

	// el minuto lo manejamos a mano para no esperar uno de verdad
	private static class LimiteConReloj extends RateLimitFilter {
		long minuto = 1000;

		LimiteConReloj(int porMinuto) {
			super(porMinuto, true);
		}

		@Override
		long currentWindow() {
			return minuto;
		}
	}

	private int pedido(LimiteConReloj limite, String ipDelCliente) throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/home");
		// todos llegan desde el proxy, cada uno con su ip en X-Forwarded-For
		request.setRemoteAddr("10.0.0.1");
		request.addHeader("X-Forwarded-For", ipDelCliente);
		MockHttpServletResponse response = new MockHttpServletResponse();
		HttpServlet pagina = new HttpServlet() {
			@Override
			protected void service(HttpServletRequest req, HttpServletResponse res) {
				res.setStatus(200);
			}
		};
		new MockFilterChain(pagina, new ForwardedHeaderFilter(), limite).doFilter(request, response);
		return response.getStatus();
	}

	@Test
	void cadaClienteDetrasDelProxyTieneSuPropioLimite() throws Exception {
		LimiteConReloj limite = new LimiteConReloj(2);

		assertEquals(200, pedido(limite, "200.1.1.1"));
		assertEquals(200, pedido(limite, "200.1.1.1"));
		assertEquals(429, pedido(limite, "200.1.1.1"));
		// otro cliente que pasa por el mismo proxy no queda bloqueado
		assertEquals(200, pedido(limite, "181.2.2.2"));
	}

	@Test
	void alCambiarElMinutoSeBorranLosContadoresViejos() throws Exception {
		LimiteConReloj limite = new LimiteConReloj(5);
		for (int i = 0; i < 50; i++)
			pedido(limite, "190.0.0." + i);
		assertEquals(50, limite.trackedClients());

		limite.minuto++;
		pedido(limite, "200.1.1.1");

		assertEquals(1, limite.trackedClients());
	}

	@Test
	void enElMinutoSiguienteElClienteVuelveAEntrar() throws Exception {
		LimiteConReloj limite = new LimiteConReloj(1);
		assertEquals(200, pedido(limite, "200.1.1.1"));
		assertEquals(429, pedido(limite, "200.1.1.1"));

		limite.minuto++;

		assertEquals(200, pedido(limite, "200.1.1.1"));
	}
}
