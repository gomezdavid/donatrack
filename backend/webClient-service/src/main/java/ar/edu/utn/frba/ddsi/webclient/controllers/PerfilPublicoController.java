package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.services.InsigniasService;
import jakarta.servlet.http.HttpSession;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;

// perfil publico del donante (sin login): nombre, categoria e insignias que eligio mostrar
@AllArgsConstructor
@Slf4j
@Controller
public class PerfilPublicoController {
    private final InsigniasService insigniasService;

    @ModelAttribute("user")
    public Object user(HttpSession session) {
        return session.getAttribute("user");
    }

    // si el donante no existe incentivos devuelve 404 y lo muestra la pagina de error
    @GetMapping("/donantes/{id}")
    public String perfil(@PathVariable Long id, Model model) {
        try {
            model.addAttribute("perfil", insigniasService.findPerfilPublico(id));
        } catch (ServerDownException e) {
            log.warn("No se pudo cargar el perfil publico del donante {}: {}", id, e.getMessage());
            model.addAttribute("warningMessage", "El servicio de incentivos no está disponible. Volvé a intentar más tarde.");
        }
        return "perfil-donante";
    }
}
