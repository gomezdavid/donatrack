package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.services.InsigniasService;
import jakarta.servlet.http.HttpSession;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// el donante elige desde Incentivos que insignias se ven en su perfil publico
@AllArgsConstructor
@Slf4j
@Controller
@RequestMapping("/donante/incentivos/insignias")
public class InsigniasController {
    private final InsigniasService insigniasService;

    @PostMapping("/{id}/visibilidad")
    public String cambiarVisibilidad(
            @PathVariable Long id,
            @RequestParam("visible") boolean visible,
            HttpSession session,
            RedirectAttributes redirect
    ) {
        Long donanteId = (Long) session.getAttribute("userId");
        try {
            insigniasService.cambiarVisibilidad(donanteId, id, visible);
            redirect.addFlashAttribute("successMessage", visible
                    ? "La insignia ahora se ve en tu perfil público."
                    : "La insignia ya no se ve en tu perfil público.");
        } catch (ServerDownException e) {
            log.warn("No se pudo cambiar la visibilidad de la insignia {}: {}", id, e.getMessage());
            redirect.addFlashAttribute("warningMessage", "No se pudo actualizar la insignia. Inténtalo de nuevo más tarde.");
        } catch (Exception e) {
            log.error("No se pudo cambiar la visibilidad de la insignia {}", id, e);
            redirect.addFlashAttribute("errorMessage", "No se pudo actualizar la insignia.");
        }
        return "redirect:/donante/incentivos";
    }
}
