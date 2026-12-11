package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.CasaDTO;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.services.FotosEntregaService;
import ar.edu.utn.frba.ddsi.webclient.services.HomeService;
import ar.edu.utn.frba.ddsi.webclient.services.InsigniasService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.print.attribute.standard.PresentationDirection;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final HomeService service;
    private final InsigniasService insigniasService;
    private final FotosEntregaService fotosEntregaService;

    @ModelAttribute("user")
    public Object user(HttpSession session) {
        return session.getAttribute("user");
    }

    @GetMapping("/")
    public String landing() {
        return "redirect:/home";
    }

    @GetMapping("/home")
    public String home(Model model) {
        try {
            model.addAttribute("donacionesDestacadas", service.findDestacadas());
        } catch (ServerDownException e) {
            model.addAttribute("donacionesDestacadas", List.of());
            model.addAttribute("warningMessage", "Algunos servidores se encuentran caidos, puede que haya fallos en la funcionalidad");
        } catch (Exception e) {
            model.addAttribute("donacionesDestacadas", List.of());
            model.addAttribute("errorMessage", "Ocurrió un error inesperado, por favor comunicarlo para su pronta correción");
        }
        // top 3 del ultimo ranking mensual con su categoria; si incentivos no responde la seccion no se muestra
        try {
            model.addAttribute("donantesDestacados", insigniasService.findDestacados());
        } catch (Exception e) {
            model.addAttribute("donantesDestacados", null);
        }
        return "home";
    }

    // la landing tiene que tener la info legal y de privacidad (requerimiento 1)
    @GetMapping("/legal")
    public String legal() {
        return "legal";
    }

    @GetMapping("/acceso")
    public String access() {
        return "redirect:/acceso/login";
    }

    @GetMapping("/mapa")
    public String mapa(Model model) {
        model.addAttribute("camiones", List.of());
        try{
            model.addAttribute("casas", service.agruparEntregasPorBeneficiario());
        } catch (ServerDownException e) {
            model.addAttribute("casas", List.of());
            model.addAttribute("warningMessage", "El servicio se encuentra caido, vuelva mas tarde");
        } catch (Exception e) {
            model.addAttribute("casas", List.of());
            model.addAttribute("errorMessage", "Ocurrió un error inesperado, vuelva mas tarde");
        }
        return "mapa";
    }

    @GetMapping("/galeria")
    public String galeria(Model model) {
        try {
            model.addAttribute("donaciones", service.findDonacionesEntregadas(12));
            if(!service.healtCheckMedia())
                model.addAttribute("warningMessage", "Algunos servidores se encuentran caidos, puede que haya fallos en la funcionalidad");
        } catch (ServerDownException e) {
            model.addAttribute("donaciones", List.of());
            model.addAttribute("warningMessage", "El servicio se encuentra caido, vuelva mas tarde");
        } catch (Exception e) {
            model.addAttribute("donaciones", List.of());
            model.addAttribute("errorMessage", "Ocurrió un error inesperado, vuelva mas tarde");
        }
        return "galeria";
    }

    @GetMapping("/galeria/imagen/{subDonacionId}")
    @ResponseBody
    public ResponseEntity<byte[]> imagenDonacion(@PathVariable Long subDonacionId) {
        return service.getImagen(subDonacionId);
    }

    // todas las fotos que subio la entidad al recibir la donacion: las usan la galeria, el mapa
    // y los paneles (quedan bajo /galeria/imagen/** que ya es publico)
    @GetMapping("/galeria/imagen/{subDonacionId}/fotos")
    @ResponseBody
    public Map<String, Integer> fotosEntrega(@PathVariable Long subDonacionId) {
        try {
            return Map.of("cantidad", fotosEntregaService.cantidad(subDonacionId));
        } catch (Exception e) {
            return Map.of("cantidad", 0);
        }
    }

    @GetMapping("/galeria/imagen/{subDonacionId}/fotos/{indice}")
    @ResponseBody
    public ResponseEntity<byte[]> fotoEntrega(@PathVariable Long subDonacionId, @PathVariable int indice) {
        return fotosEntregaService.foto(subDonacionId, indice);
    }
}
