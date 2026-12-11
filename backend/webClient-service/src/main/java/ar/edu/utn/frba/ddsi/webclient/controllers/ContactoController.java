package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.notificaciones.MedioNotificacion;
import ar.edu.utn.frba.ddsi.webclient.services.ContactoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// medios de contacto del perfil. lo usan el donante y la entidad, cada uno desde su
// seccion (las rutas cuelgan de /donante y /beneficiario, asi les aplica el control de rol).
// el usuario sale de la sesion, nunca del formulario: nadie puede tocar contactos ajenos
@AllArgsConstructor
@Controller
public class ContactoController {

    private final ContactoService contactoService;

    @PostMapping({"/donante/perfil/contactos", "/beneficiario/perfil/contactos"})
    public String agregarContacto(
            @RequestParam MedioNotificacion medio,
            @RequestParam String identificador,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            contactoService.agregarContacto(usuarioId(session), medio, identificador);
            redirectAttributes.addFlashAttribute("successMessage", "Contacto agregado.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    contactoService.motivo(e, "No se pudo agregar el contacto. Probá de nuevo en un rato."));
        }
        return volverAlPerfil(request);
    }

    @PostMapping({"/donante/perfil/contactos/editar", "/beneficiario/perfil/contactos/editar"})
    public String editarContacto(
            @RequestParam MedioNotificacion medio,
            @RequestParam String identificador,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            contactoService.modificarContacto(usuarioId(session), medio, identificador);
            redirectAttributes.addFlashAttribute("successMessage", "Contacto actualizado.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    contactoService.motivo(e, "No se pudo actualizar el contacto. Probá de nuevo en un rato."));
        }
        return volverAlPerfil(request);
    }

    @PostMapping({"/donante/perfil/contactos/eliminar", "/beneficiario/perfil/contactos/eliminar"})
    public String eliminarContacto(
            @RequestParam MedioNotificacion medio,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            contactoService.eliminarContacto(usuarioId(session), medio);
            redirectAttributes.addFlashAttribute("successMessage", "Contacto eliminado.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    contactoService.motivo(e, "No se pudo eliminar el contacto."));
        }
        return volverAlPerfil(request);
    }

    @PostMapping({"/donante/perfil/contactos/predeterminado", "/beneficiario/perfil/contactos/predeterminado"})
    public String marcarContactoPredeterminado(
            @RequestParam MedioNotificacion medio,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            contactoService.marcarPredeterminado(usuarioId(session), medio);
            redirectAttributes.addFlashAttribute("successMessage", "Ahora te avisamos por ese medio.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    contactoService.motivo(e, "No se pudo cambiar el medio predeterminado."));
        }
        return volverAlPerfil(request);
    }

    // donante y entidad comparten id con su usuario, y los dos tienen "user" en la sesion
    private Long usuarioId(HttpSession session) {
        return ((UsuarioResponse) session.getAttribute("user")).id();
    }

    private String volverAlPerfil(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/beneficiario")
                ? "redirect:/beneficiario/perfil"
                : "redirect:/donante?section=perfil";
    }
}
