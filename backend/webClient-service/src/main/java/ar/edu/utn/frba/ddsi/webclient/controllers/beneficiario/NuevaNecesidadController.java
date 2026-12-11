package ar.edu.utn.frba.ddsi.webclient.controllers.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.BenNuevaNecReq;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.BenNuevaNecRes;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.PedidoDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.CategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.scopes.BorradorNecesidad;
import ar.edu.utn.frba.ddsi.webclient.services.beneficiario.NuevaNecesidadService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/beneficiario/nueva-necesidad")
@RequiredArgsConstructor
public class NuevaNecesidadController {
	private final BorradorNecesidad     borrador;
	private final NuevaNecesidadService service;

	@ModelAttribute("beneficiario")
	public BeneficiarioResponse beneficiario(HttpSession session) {
		return (BeneficiarioResponse) session.getAttribute("beneficiario");
	}

	@ModelAttribute("draft")
	BenNuevaNecRes draft() {
		return borrador.get();
	}

	@ModelAttribute("pedido")
	SubCategoriaResponse subCategoria() {
		if(borrador.getPedId() != null)
			return service.getSubcategoria(borrador);
		return null;
	}

	@GetMapping
	String landing(Model model) {
		Pagina<Object> vacia = new Pagina<>(List.of(), 0,0,0);
		try{
			model.addAttribute("categorias", service.getCategorias(borrador));
			model.addAttribute("subcategorias", service.getSubCategorias(borrador));
			model.addAttribute("categoria", service.getCategoria(borrador));
			model.addAttribute("pedido", service.getSubcategoria(borrador));
		} catch (ServerDownException e) {
			model.addAttribute("categorias", vacia);
			model.addAttribute("subcategorias", vacia);
			model.addAttribute("categoria", null);
			model.addAttribute("pedido", null);
			model.addAttribute("warningMessage", "El servicio se encuentra caido, por favor intentar mas tarde");
		} catch (Exception e) {
			model.addAttribute("categorias", vacia);
			model.addAttribute("subcategorias", vacia);
			model.addAttribute("categoria", null);
			model.addAttribute("pedido", null);
			model.addAttribute("errorMessage", "Ocurrio un error inesperado, por favor avisar");
		}

		return "beneficiario/nuevaNecesidad";
	}

	@PostMapping
	String buscar(
			BenNuevaNecReq request,
			RedirectAttributes redirectAttributes
	) {
		boolean cero = false;
		if(request.borrar() != null)
			borrador.eliminarPedido(request.borrar());

		// el pedido no entra a la lista si la cantidad falta o no es positiva
		boolean quiereAgregar = request.agregar() != null
				|| (request.buscar() != null && request.cantidad() != null);
		if (quiereAgregar && (request.cantidad() == null || request.cantidad() <= 0)) {
			redirectAttributes.addFlashAttribute("errorMessage", request.cantidad() == null
					? "Ingresá la cantidad del pedido."
					: "La cantidad del pedido debe ser mayor a 0.");
			borrador.actualizar(request);
			borrador.setCantidad(null);
			return "redirect:/beneficiario/nueva-necesidad";
		}

		if(quiereAgregar) {
			// sin un producto elegido no hay que agregar (antes tiraba NullPointerException y un 500)
			SubCategoriaResponse subcategoria = service.getSubcategoria(borrador);
			if (subcategoria == null && request.agregar() == null) {
				// estaba buscando con una cantidad cargada pero todavia sin producto: no se agrega nada
				borrador.actualizar(request);
				return "redirect:/beneficiario/nueva-necesidad";
			}
			if (subcategoria == null) {
				redirectAttributes.addFlashAttribute("errorMessage", "Elegí la categoría y el producto antes de agregar el pedido.");
				borrador.actualizar(request);
				return "redirect:/beneficiario/nueva-necesidad";
			}
			borrador.setCantidad(request.cantidad());
			borrador.agregarPedido(subcategoria);
			cero = true;
		}
		borrador.actualizar(request);

		if(cero) borrador.setCantidad(null);
		return "redirect:/beneficiario/nueva-necesidad";
	}


	@PostMapping("/registrar")
	String registrar(
			BenNuevaNecReq req,
			RedirectAttributes redirectAttributes,
			HttpSession session
	) {
		borrador.actualizar(req);
		var lista = borrador.getPedidos();

		String error = getError(lista);

		if (error != null) {
			redirectAttributes.addFlashAttribute("errorMessage", error);
			return "redirect:/beneficiario/nueva-necesidad";
		}
		else {
			try {
				Long id = service.registrar(getBenId(session), borrador, lista);
				borrador.limpiarTodo();
				return "redirect:/beneficiario/mis-necesidades/" + id;
			} catch (Exception e) {
				redirectAttributes.addFlashAttribute("errorMessage", "ocurrió un error por favor intente en unos instantes");
				return "redirect:/beneficiario/nueva-necesidad";
			}
		}
	}

	private String getError(List<PedidoDTO> lista) {
		String error = null;
		if (borrador.getDescripcion() == null || borrador.getDescripcion().isBlank())
			error = "Agregá una descripción de la necesidad.";
		else if (!"recurrente".equals(borrador.getTipo()) && !"extraordinaria".equals(borrador.getTipo()))
			error = "Elegí el tipo de necesidad.";
		else if ("recurrente".equals(borrador.getTipo()) && (borrador.getCantidadDias() == null || borrador.getCantidadDias() < 1))
			error = "Ingresá un número de días mayor a 0.";
		else if (lista.isEmpty())
			error = "Agregá al menos un pedido.";
		else if (lista.stream().anyMatch(p -> p.objetivo() == null || p.objetivo() <= 0))
			error = "Las cantidades de los pedidos deben ser mayores a 0.";

		return error;
	}

	private Long getBenId(HttpSession session) {
		return ((BeneficiarioResponse) session.getAttribute("beneficiario")).id();
	}
}