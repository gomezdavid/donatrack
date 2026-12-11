package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.webclient.services.ContactoService;
import ar.edu.utn.frba.ddsi.webclient.services.CuentaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;


@AllArgsConstructor
@Controller
public class CuentaController {

    private final CuentaService cuentaService;
    private final ContactoService contactoService;

    @PostMapping({"/donante/perfil/contrasena", "/beneficiario/perfil/contrasena"})
    public String cambiarContrasena(
            @RequestParam String actual,
            @RequestParam String nueva,
            @RequestParam String repetida,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        if (!nueva.equals(repetida)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Las dos contraseñas nuevas no coinciden.");
        } else {
            try {
                Long usuarioId = ((UsuarioResponse) session.getAttribute("user")).id();
                cuentaService.cambiarContrasena(usuarioId, actual, nueva);
                redirectAttributes.addFlashAttribute("successMessage", "Listo, la próxima vez entrás con la contraseña nueva.");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage",
                        contactoService.motivo(e, "No se pudo cambiar la contraseña. Probá de nuevo en un rato."));
            }
        }
        return request.getRequestURI().startsWith("/beneficiario")
                ? "redirect:/beneficiario/perfil"
                : "redirect:/donante/perfil";
    }
}
