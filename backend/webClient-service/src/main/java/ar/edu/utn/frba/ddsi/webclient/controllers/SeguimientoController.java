package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.CamionSeguimientoDTO;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.services.SeguimientoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.SessionAttribute;

import java.util.List;

@Slf4j
@Controller
@RequiredArgsConstructor
public class SeguimientoController {

	private final SeguimientoService service;

	// link del mail de inicio de ruta: cada uno cae en su mapa de seguimiento (entidad y donante
	// lo tienen en el inicio del panel). si no hay sesion pasa por el login
	@GetMapping("/acceso/seguimiento")
	public String seguimiento(@SessionAttribute(name = "rol", required = false) String rol) {
		if (rol == null)
			return "redirect:/acceso/login";
		return switch (rol) {
			case "BENEFICIARIO"  -> "redirect:/beneficiario";
			case "DONANTE"       -> "redirect:/donante";
			case "ADMINISTRADOR" -> "redirect:/admin/seguimiento";
			default              -> "redirect:/acceso/login";
		};
	}

	@GetMapping("/admin/seguimiento")
	public String dashboard(Model model) {
		model.addAttribute("topbarTitle", "Seguimiento de camiones");
		model.addAttribute("activeSection", "seguimiento");

		try {
			model.addAttribute("camiones", service.camiones());
		} catch (ServerDownException e) {
			model.addAttribute("camiones", List.of());
			model.addAttribute("warningMessage", "Logística no responde: no se pueden mostrar los camiones por ahora");
		} catch (Exception e) {
			log.warn("No se pudo armar el seguimiento de camiones: {}", e.getMessage());
			model.addAttribute("camiones", List.of());
			model.addAttribute("errorMessage", "No pudimos cargar la posición de los camiones");
		}

		try {
			model.addAttribute("noRecibidas", service.entregasNoRecibidas());
		} catch (Exception e) {
			log.warn("No se pudieron traer las entregas no recibidas: {}", e.getMessage());
			model.addAttribute("noRecibidas", List.of());
		}
		return "admin/seguimiento";
	}

	// lo consulta el dashboard cada unos segundos para mover los camiones sin recargar
	@GetMapping("/admin/seguimiento/camiones")
	@ResponseBody
	public ResponseEntity<List<CamionSeguimientoDTO>> camiones() {
		try {
			return ResponseEntity.ok(service.camiones());
		} catch (Exception e) {
			log.warn("No se pudo refrescar el seguimiento de camiones: {}", e.getMessage());
			return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
		}
	}
}
