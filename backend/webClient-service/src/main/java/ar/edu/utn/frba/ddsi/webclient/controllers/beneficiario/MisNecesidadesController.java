package ar.edu.utn.frba.ddsi.webclient.controllers.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.BenNecesidadesReq;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.BenNecesidadesRes;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad.NecesidadResponse;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.mappers.BeneficiarioMapper;
import ar.edu.utn.frba.ddsi.webclient.scopes.BuscadorNecesidad;
import ar.edu.utn.frba.ddsi.webclient.services.beneficiario.MisNecesidadesService;
import jakarta.servlet.http.HttpSession;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Controller
@RequestMapping("/beneficiario/mis-necesidades")
@AllArgsConstructor
public class MisNecesidadesController {
	private final BuscadorNecesidad buscador;
	private final MisNecesidadesService service;

	private final static Set<String> TIPOS = Set.of("recurrente", "extraordinaria");

	@ModelAttribute("beneficiario")
	public BeneficiarioResponse beneficiario(HttpSession session) {
		return (BeneficiarioResponse) session.getAttribute("beneficiario");
	}

	@ModelAttribute("tiposNecesidad")
	Map<String, String> tiposNecesidad() {
		return BeneficiarioMapper.toEstadoLegible(TIPOS.stream().toList());
	}

	@ModelAttribute("filtro")
	BenNecesidadesRes filtros() {
		return buscador.toFiltroModel();
	}

	@GetMapping("/{id}")
	String getNecesidad(
			@PathVariable Long id,
			@RequestParam(defaultValue = "1") int pagina,
			Model model,
			HttpSession session,
			RedirectAttributes redirect
	) {
		try {
			NecesidadResponse necesidad = service.findNecesidad(getBenId(session), id, pagina);
			model.addAttribute("estadoEtiquetas", BeneficiarioMapper.toEstadoLegible(service.findAllEstadosNecesidad()));
			model.addAttribute("necesidad", necesidad);
			model.addAttribute("pagina", pagina);
			return "beneficiario/mis-necesidades/detalle";
		} catch (ResourceNotFoundException e) {
			redirect.addFlashAttribute("errorMessage", "Necesidad no encontrada");
			return "redirect:/beneficiario/mis-necesidades";
		} catch (ServerDownException e) {
			redirect.addFlashAttribute("errorMessage", "el servicio se encuentra caido, intente mas tarde");
			return "redirect:/beneficiario/mis-necesidades";
		}
	}

	@GetMapping
	String listar(Model model, HttpSession session) {
		Pagina<Object> vacia = new Pagina<>(List.of(), 0,0,0);

		try {
			model.addAttribute("estadoEtiquetas", BeneficiarioMapper.toEstadoLegible(service.findAllEstadosNecesidad()));
			model.addAttribute("subcategoria", service.getSubCategoria(buscador.getSubId()));
			model.addAttribute("subcategorias", service.getSubCategorias(buscador.getQuery()));
			model.addAttribute("necesidades", service.findNecesidades(getBenId(session), buscador));
		} catch (ServerDownException e) {
			model.addAttribute("estadoEtiquetas", Map.of());
			model.addAttribute("subcategoria", null);
			model.addAttribute("subcategorias", vacia);
			model.addAttribute("necesidades", vacia);
			model.addAttribute("warningMessage", "alguno de nuestros servicios se encuentran caidos, tiene funcionalidad limitada");
		} catch (Exception e) {
			model.addAttribute("estadoEtiquetas", Map.of());
			model.addAttribute("subcategoria", null);
			model.addAttribute("necesidades", vacia);
			model.addAttribute("subcategorias", vacia);
			model.addAttribute("errorMessage", "ocurrió un error inesperado, por favor notificarlo");
		}

		return "beneficiario/mis-necesidades/layout";
	}

	@GetMapping(params = "clear")
	String buscar() {
		buscador.limpiar();
		return "redirect:/beneficiario/mis-necesidades";
	}

	@PostMapping("/{id}")
	String finalizarRepeticion(
			@PathVariable Long id,
			@RequestParam(defaultValue = "1") int pagina,
			HttpSession session,
			RedirectAttributes redirect
	) {
		try {
			NecesidadResponse necesidad = service.findNecesidad(getBenId(session), id, pagina);
			service.finalizarRepeticion(getBenId(session), necesidad);
			return "redirect:/beneficiario/mis-necesidades/" + id + "?pagina=" + pagina;
		} catch (ResourceNotFoundException e){
			redirect.addFlashAttribute("error", "Necesidad no encontrada");
			return "redirect:/beneficiario/mis-necesidades";
		} catch (ServerDownException e) {
			redirect.addFlashAttribute("error", "el servicio se encuentra caido, intente mas tarde");
			return "redirect:/beneficiario/mis-necesidades";
		}
	}

	@PostMapping
	String getFiltro(BenNecesidadesReq req) {
		if(req.clear() != null) buscador.limpiar();
		else buscador.actualizar(req);
		return "redirect:/beneficiario/mis-necesidades";
	}

	@PostMapping("/acceder")
	String acceder(
			@RequestParam(required = false) Long necesidadId,
			HttpSession session,
			RedirectAttributes redirect
	) {
		if (necesidadId == null) {
			redirect.addFlashAttribute("error", "Ingresá el código de la necesidad");
			return "redirect:/beneficiario/mis-necesidades";
		}
		try {
			service.findNecesidad(getBenId(session), necesidadId, 1);
			return "redirect:/beneficiario/mis-necesidades/" + necesidadId;
		} catch (ResourceNotFoundException e) {
			redirect.addFlashAttribute("error", "Necesidad no encontrada");
			return "redirect:/beneficiario/mis-necesidades";
		} catch (ServerDownException e ) {
			redirect.addFlashAttribute("error", "El servicio se encuentra caido, intente mas tarde");
			return "redirect:/beneficiario/mis-necesidades";
		}
	}

	private Long getBenId(HttpSession session) {
		BeneficiarioResponse ben = (BeneficiarioResponse) session.getAttribute("beneficiario");
		if(ben == null) return null;
		return ben.id();
	}
}
