package ar.edu.utn.frba.ddsi.webclient.controllers.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.CamionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.UbicacionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.mappers.UbicacionMapper;
import ar.edu.utn.frba.ddsi.webclient.services.ContactoService;
import ar.edu.utn.frba.ddsi.webclient.services.NotificacionService;
import ar.edu.utn.frba.ddsi.webclient.services.UbicacionesService;
import ar.edu.utn.frba.ddsi.webclient.services.beneficiario.BeneficiarioService;
import ar.edu.utn.frba.ddsi.webclient.utils.MensajeError;
import jakarta.servlet.http.HttpSession;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;


@AllArgsConstructor
@RequestMapping("/beneficiario")
@Controller
public class BeneficiarioController {
	private static final Logger log = LoggerFactory.getLogger(BeneficiarioController.class);
	private final BeneficiarioService service;
	private final ContactoService contactoService;
	private final NotificacionService notificacionService;
	private final UbicacionesService ubicacionesService;

    @ModelAttribute("beneficiario")
    public BeneficiarioResponse beneficiario(HttpSession session) {
        return (BeneficiarioResponse) session.getAttribute("beneficiario");
    }

    @GetMapping
    public String home(
			@RequestParam(name = "page", defaultValue = "1") Long pag,
			@RequestParam(name = "size", defaultValue = "10") Long size,
			Model model,
			HttpSession session
	) {
	    BeneficiarioResponse beneficiario = beneficiario(session);

		try {
			List<CamionDTO> camiones = ubicacionesService.getPedidos(beneficiario);
			session.setAttribute("camionesId", camiones.stream().map(CamionDTO::id).toList());
			model.addAttribute("camiones", camiones);
			// la sede de la entidad con todo lo que viene en camino
			model.addAttribute("casas", List.of(UbicacionMapper.toCasaDTO(beneficiario,
					camiones.stream().flatMap(c -> c.pedidos().stream()).toList())));
		} catch (ServerDownException e) {
			session.setAttribute("camionesId", List.of());
			model.addAttribute("camiones", List.of());
			model.addAttribute("casas", List.of(UbicacionMapper.toCasaDTO(beneficiario, List.of())));
			model.addAttribute("warningMessage", "El servicio se encuentra caido, puede ver funcionalidad limitada");
		} catch (Exception e) {
			session.setAttribute("camionesId", List.of());
			model.addAttribute("camiones", List.of());
			model.addAttribute("casas", List.of(UbicacionMapper.toCasaDTO(beneficiario, List.of())));
			model.addAttribute("errorMessage", "Ocurrió un error inesperado, por favor notificarlo");
		}

	    return "beneficiario/inicio";
    }

	@GetMapping("/perfil")
	public String perfil(HttpSession session, Model model) {
		try {
			var destinatario = contactoService.findContactos(getBenId(session));
			model.addAttribute("destinatario", destinatario);
			model.addAttribute("mediosDisponibles", contactoService.mediosDisponibles(destinatario));
			model.addAttribute("contactosBase", "/beneficiario/perfil/contactos");
		} catch (ServerDownException e) {
			model.addAttribute("destinatario", null);
			model.addAttribute("mediosDisponibles", List.of());
			model.addAttribute("contactosBase", "/beneficiario/perfil/contactos");
			model.addAttribute("warningMessage", "el servicio se encuentra caído, por favor intente mas tarde");
		} catch (Exception e) {
			model.addAttribute("destinatario", null);
			model.addAttribute("mediosDisponibles", List.of());
			model.addAttribute("contactosBase", "/beneficiario/perfil/contactos");
			model.addAttribute("errorMessage", "ocurrió un error, por favor intentelo mas tarde");
		}
		return "beneficiario/perfil";
	}

	@GetMapping("/notificaciones")
	public String notificaciones(
			@RequestParam(name = "page", defaultValue = "0") int pagina,
			HttpSession session,
			Model model
	) {
		try {
			model.addAttribute("notificaciones", notificacionService.misNotificaciones(getBenId(session), pagina));
		} catch (Exception e) {
			model.addAttribute("notificaciones", new Pagina<Object> (List.of(),0,0,0));
			model.addAttribute("warningMessage", "El servicio se encuentra caido, por favor intente mas tarde");
		}

		return "beneficiario/notificaciones";
	}

	// opcion=no-recibida abre directo el formulario para avisar que la entrega no llego
	@GetMapping("/confirmar")
	public String confirmar(
			@RequestParam(name = "codigo", required = false) Long codigo,
			@RequestParam(name = "opcion", required = false) String opcion,
			Model model
	) {
		model.addAttribute("codigo", codigo);
		model.addAttribute("noRecibida", "no-recibida".equals(opcion));
		model.addAttribute("maxFotos", BeneficiarioService.MAX_FOTOS);
		return "beneficiario/confirmar";
	}

	@PostMapping(value = "/confirmar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public String confirmarDonacion(
			@RequestParam(value = "codigoDonacion", required = false) Long codigoDonacion,
			@RequestParam(value = "comentario",     required = false) String comentario,
			@RequestParam(value = "fotoEntrega",    required = false) List<MultipartFile> fotos,
			RedirectAttributes redirectAttributes
	) {
		String volver = "redirect:/beneficiario/confirmar" + (codigoDonacion != null ? "?codigo=" + codigoDonacion : "");
		if (codigoDonacion == null) {
			redirectAttributes.addFlashAttribute("errorMessage", "Ingresá el código de la donación.");
			return volver;
		}
		try {
			BeneficiarioService.validarFotos(fotos);
			log.info("fotos validadas");
		} catch (BadRequestException e) {
			redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
			return volver;
		}

		int fallidas;
		try {
			fallidas = service.confirmarEntrega(codigoDonacion, comentario, fotos);
		} catch (Exception e) {
			log.warn("No se pudo registrar la respuesta de la entrega {}: {}", codigoDonacion, e.getMessage());
			redirectAttributes.addFlashAttribute("errorMessage", motivoDeRechazo(codigoDonacion, e));
			return volver;
		}

		if (fallidas > 0)
			redirectAttributes.addFlashAttribute("warningMessage",
					"La donación quedó confirmada, pero no pudimos guardar " + fallidas + " de las fotos.");
		else
			redirectAttributes.addFlashAttribute("successMessage", "¡Donación confirmada! Gracias por subir las fotos.");
		return "redirect:/beneficiario/confirmar";
	}

	@PostMapping("/confirmar/no-recibida")
	public String informarNoRecibida(
			@RequestParam(value = "codigoDonacion", required = false) Long codigoDonacion,
			@RequestParam(value = "motivo",         required = false) String motivo,
			@RequestParam(value = "detalle",        required = false) String detalle,
			RedirectAttributes redirectAttributes
	) {
		String volver = "redirect:/beneficiario/confirmar?opcion=no-recibida"
				+ (codigoDonacion != null ? "&codigo=" + codigoDonacion : "");
		if (codigoDonacion == null) {
			redirectAttributes.addFlashAttribute("errorMessage", "Ingresá el código de la donación.");
			return volver;
		}

		// el motivo elegido y lo que agrega la entidad van juntos como justificacion
		String texto = String.join(": ", java.util.stream.Stream.of(motivo, detalle)
				.filter(s -> s != null && !s.isBlank())
				.map(String::trim)
				.toList());
		if (texto.isBlank()) {
			redirectAttributes.addFlashAttribute("errorMessage", "Contanos qué pasó con la entrega.");
			return volver;
		}

		try {
			service.informarNoRecibida(codigoDonacion, texto);
		} catch (Exception e) {
			log.warn("No se pudo registrar la respuesta de la entrega {}: {}", codigoDonacion, e.getMessage());
			redirectAttributes.addFlashAttribute("errorMessage", motivoDeRechazo(codigoDonacion, e));
			return volver;
		}

		redirectAttributes.addFlashAttribute("successMessage",
				"Registramos que la entrega #" + codigoDonacion + " no llegó. Le avisamos al donante y al equipo de DonaTrack para revisarlo.");
		return "redirect:/beneficiario/confirmar";
	}

	// logistica responde 404 si no existe, 400 si no esta en camino y 403 si es de otra entidad
	private String motivoDeRechazo(Long codigo, Exception e) {
		if (e instanceof ServerDownException)
			return "Nuestros servicios se encuentran caídos, intente mas tarde.";
		if (e instanceof ResourceNotFoundException)
			return "No encontramos una entrega con el código #" + codigo + ".";
		if (e instanceof BadRequestException)
			return "La entrega #" + codigo + " no está en camino: solo se puede responder por entregas en traslado.";
		return "No pudimos registrar tu respuesta. Revisá que el código #" + codigo + " sea de una entrega dirigida a tu entidad.";
	}

	@GetMapping("/camiones/posiciones")
	@ResponseBody
	public List<UbicacionDTO> posiciones(HttpSession session) {
		@SuppressWarnings("unchecked")
		List<Long> ids = (List<Long>) session.getAttribute("camionesId");
		if (ids == null || ids.isEmpty()) return List.of();
		try {
			return ubicacionesService.updateUbicaciones(ids);
		} catch (Exception e) {
			return List.of();
		}
	}

	private Long getBenId(HttpSession session) {
		return ((BeneficiarioResponse) session.getAttribute("beneficiario")).id();
	}
}