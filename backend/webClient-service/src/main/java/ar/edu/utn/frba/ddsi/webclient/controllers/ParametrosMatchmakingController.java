package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion.ParametrosMatchmakingRequest;
import ar.edu.utn.frba.ddsi.webclient.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.services.ParametrosMatchmakingService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// seccion del panel de admin para los pesos del matchmaking. Va en su propia pagina (con el
// mismo layout y menu) para no cargar todo el panel cada vez que se guardan
@AllArgsConstructor
@Slf4j
@Controller
public class ParametrosMatchmakingController {
    private static final String SECCION = "matchmaking";

    private final ParametrosMatchmakingService service;

    @GetMapping("/admin/matchmaking")
    public String parametros(Model model) {
        model.addAttribute("activeSection", SECCION);
        model.addAttribute("topbarTitle", "Parámetros de asignación");

        // si se vuelve de un guardado fallido el formulario muestra lo que se habia cargado
        if (model.containsAttribute("ingresados")) return "admin-matchmaking";

        try {
            model.addAttribute("parametros", service.obtener());
        } catch (ServerDownException e) {
            log.warn("No se pudieron cargar los parametros de matchmaking: {}", e.getMessage());
            model.addAttribute("warningMessage", "El servicio de donaciones no está disponible. Intentá de nuevo más tarde.");
        } catch (Exception e) {
            log.error("No se pudieron cargar los parametros de matchmaking", e);
            model.addAttribute("errorMessage", "No se pudieron cargar los parámetros de asignación.");
        }
        return "admin-matchmaking";
    }

    @PostMapping("/admin/matchmaking")
    public String guardar(
            @RequestParam(name = "pesoTextual", required = false) Double pesoTextual,
            @RequestParam(name = "pesoVolumen", required = false) Double pesoVolumen,
            @RequestParam(name = "pesoTipo", required = false) Double pesoTipo,
            @RequestParam(name = "factorSuavizado", required = false) Double factorSuavizado,
            RedirectAttributes redirect
    ) {
        ParametrosMatchmakingRequest request = new ParametrosMatchmakingRequest(pesoTextual, pesoVolumen, pesoTipo, factorSuavizado);
        try {
            service.actualizar(request);
            redirect.addFlashAttribute("successMessage", "Parámetros guardados: se usan desde la próxima ejecución del matchmaking.");
            return "redirect:/admin/matchmaking";
        } catch (BadRequestException e) {
            String motivo = service.motivo(e);
            redirect.addFlashAttribute("errorMessage", motivo != null ? "No se guardaron los cambios: " + motivo : "No se guardaron los cambios. Revisá los valores.");
        } catch (ServerDownException e) {
            log.warn("No se pudieron guardar los parametros de matchmaking: {}", e.getMessage());
            redirect.addFlashAttribute("warningMessage", "El servicio de donaciones no está disponible. Intentá de nuevo más tarde.");
        } catch (Exception e) {
            log.error("No se pudieron guardar los parametros de matchmaking", e);
            redirect.addFlashAttribute("errorMessage", "No se pudieron guardar los parámetros de asignación.");
        }
        redirect.addFlashAttribute("ingresados", request);
        return "redirect:/admin/matchmaking";
    }
}
