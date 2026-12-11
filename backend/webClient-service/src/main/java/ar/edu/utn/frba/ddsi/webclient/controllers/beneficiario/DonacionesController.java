package ar.edu.utn.frba.ddsi.webclient.controllers.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.BenDonacionesReq;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.BenDonacionesRes;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.scopes.BuscadorDonacion;
import ar.edu.utn.frba.ddsi.webclient.services.beneficiario.DonacionesAsignadasService;
import jakarta.servlet.http.HttpSession;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@AllArgsConstructor
@RequestMapping("/beneficiario/donaciones")
@Controller
public class DonacionesController {

	final private DonacionesAsignadasService service;
	final private BuscadorDonacion buscador;

	@ModelAttribute("estados")
	public Map<String, String> estados() {
		return service.ESTADOS;
	}

	private Pagina<SubDonacionResponse> subDonaciones(HttpSession session) {
		return service.findDonaciones(getBenId(session), buscador);
	}

	private SubCategoriaResponse subcategoria() {
		return buscador.getSubId() != null ? service.getSubCategoria(buscador.getSubId()) : null;
	}

	@ModelAttribute("filtro")
	public BenDonacionesRes filtro() {
		return buscador.toFiltroModel();
	}

	@GetMapping
	public String donaciones(
			Model model,
			HttpSession session
	) {
		Pagina<Object> paginaVacia = new Pagina<>(List.of(), 0, 0,0);
		try {
			model.addAttribute("donaciones", subDonaciones(session));
			model.addAttribute("subcategorias", service.getSubCategorias(buscador.getQuery()));
			model.addAttribute("subcategoria", subcategoria());
		} catch (ServerDownException e) {
			model.addAttribute("subcategorias", paginaVacia);
			model.addAttribute("donaciones", paginaVacia);
			model.addAttribute("subcategoria", null);
			model.addAttribute("warningMessage", "alguno de nuestros servicios se encuentran caidos, tiene funcionalidad limitada");
		} catch (Exception e) {
			model.addAttribute("subcategorias", paginaVacia);
			model.addAttribute("donaciones", paginaVacia);
			model.addAttribute("subcategoria", null);
			model.addAttribute("errorMessage", "ocurrió un error inesperado, por favor notificarlo");
		}

		return "beneficiario/donaciones";
	}

	@GetMapping("/imagenes/{id}")
	public ResponseEntity<byte[]> getImagen(@PathVariable Long id) {
		return service.getImagenSubdonacion(id);
	}

	@PostMapping
	public String filtrar(@ModelAttribute BenDonacionesReq request) {
		if(request.limpiar() != null)
			buscador.limpiar();
		else
			buscador.actualizar(request);

		return "redirect:/beneficiario/donaciones";
	}

	private Long getBenId(HttpSession session) {
		return ((BeneficiarioResponse) session.getAttribute("beneficiario")).id();
	}
}
