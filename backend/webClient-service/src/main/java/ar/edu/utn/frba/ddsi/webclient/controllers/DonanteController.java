package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.UbicacionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PagNomQuery;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.CamionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.donante.EntidadRegistradaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.donante.MisionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.services.*;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@AllArgsConstructor
@Slf4j
@RequestMapping("/donante")
@Controller
public class DonanteController {
    private final HomeService         homeService;
    private final DonanteService      donanteService;
    private final ContactoService     contactoService;
    private final UbicacionesService  ubicacionesService;
    private final NotificacionService notificacionService;

    private static final List<String> SECCIONES = List.of(
            "inicio", "donaciones", "entidades", "incentivos", "perfil", "notificaciones"
    );

    @ModelAttribute("donanteObj")
    public DonanteResponse donanteObj(HttpSession session) {
        return (DonanteResponse) session.getAttribute("donante");
    }

    @GetMapping("/donaciones/imagen/{id}")
    public ResponseEntity<byte[]> imagenDonacion(@PathVariable Long id) {
        return donanteService.getImagenSubdonacion(id);
    }

    @GetMapping("/incentivos")
    public String incentivos(
            HttpSession session, Model model
    ) {
        // si algo falla, cargarIncentivos ya deja el aviso para el usuario en el modelo
        cargarIncentivos(session, model);
        return "donante/incentivos";
    }

    // lo pide incentivos.js cada unos segundos: devuelve solo el bloque de misiones e insignias.
    // si incentivos no responde va un 503 y la pagina se queda con lo que ya mostraba
    @GetMapping("/incentivos/fragmento")
    public String incentivosFragmento(
            HttpSession session, Model model, HttpServletResponse response
    ) {
        if (cargarIncentivos(session, model) != EstadoCarga.OK)
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);

        return "donante/incentivos :: contenido";
    }

    private enum EstadoCarga { OK, WARNING, ERROR }

    private EstadoCarga cargarIncentivos(HttpSession session, Model model) {
        Long donanteId = (Long) session.getAttribute("userId");
        boolean warning = false;
        boolean error = false;

        try {
            var progresoMisiones = donanteService.findMisiones(donanteId);
            model.addAttribute("categoriaActual", progresoMisiones.categoriaActual());
            model.addAttribute("misiones", progresoMisiones.misiones().stream()
                    .map(m -> new MisionDTO(
                            m.id(), m.categoria(), m.nombre(), m.descripcion(), m.progresoActual(),
                            m.progresoTotal(), m.progresoRestante(), m.estado()))
                    .toList());
        } catch (ServerDownException e) {
            warning = true;
            mostrarFallo(model, "warningMessage", "No se pudieron cargar tus incentivos. Inténtalo de nuevo más tarde.", "cargar los incentivos", e);
        } catch (Exception e) {
            error = true;
            mostrarFallo(model, "errorMessage", "No se pudieron cargar tus incentivos. Inténtalo de nuevo más tarde.", "cargar los incentivos", e);
        }

        if(warning || error) {
            model.addAttribute("categoriaActual", "Colaborador");
            model.addAttribute("misiones", List.of());
        }

        try {
            model.addAttribute("insignias", donanteService.findInsignias(donanteId));
        } catch (ServerDownException e) {
            model.addAttribute("insignias", List.of());
            warning = true;
            mostrarFallo(model, "warningMessage", "No se pudieron cargar tus incentivos. Inténtalo de nuevo más tarde.", "cargar las insignias", e);
        } catch (Exception e) {
            model.addAttribute("insignias", List.of());
            error = true;
            mostrarFallo(model, "errorMessage", "No se pudieron cargar tus incentivos. Inténtalo de nuevo más tarde.", "cargar las insignias", e);
        }

        return error ? EstadoCarga.ERROR : (warning ? EstadoCarga.WARNING : EstadoCarga.OK);
    }

    @GetMapping("/notificaciones")
    public String notificaciones(
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "size", required = false) Integer size,
            Model model, HttpSession session
    ) {

        Long donanteIdNotif = (Long) session.getAttribute("userId");
        try {
            model.addAttribute("notificaciones", notificacionService.misNotificaciones(donanteIdNotif, page != null ? page : 0));
            return "donante/notificaciones";
        } catch (ServerDownException e) {
            mostrarFallo(model, "warningMessage", "No se pudieron cargar tus notificaciones. Inténtalo de nuevo más tarde.", "cargar las notificaciones", e);
        } catch (Exception e) {
            mostrarFallo(model, "errorMessage", "No se pudieron cargar tus notificaciones. Inténtalo de nuevo más tarde.", "cargar las notificaciones", e);
        }
        model.addAttribute("notificaciones", new Pagina<Object>(List.of(), page != null ? page : 0, size != null ? size : 10, 0));
        return "donante/notificaciones";
    }

    @GetMapping("/entidades")
    public String entidades(
            @RequestParam(name = "entidad.nombre", required = false) String entidadNombre,
            @RequestParam(name = "entidad.pag", required = false) Integer entidadPagina,
            Model model
    ) {
        PagNomQuery query = new PagNomQuery(entidadPagina != null ? entidadPagina : 1, entidadNombre != null ? entidadNombre : "");
        model.addAttribute("entidadQuery", query);

        try {
            Pagina<EntidadRegistradaDTO> entidades = donanteService.findEntidadesRegistradas(query);
            model.addAttribute("entidades", entidades);
            return "donante/entidades";
        } catch (ServerDownException e) {
            mostrarFallo(model, "warningMessage", "No se pudieron cargar las entidades. Inténtalo de nuevo más tarde.", "cargar las entidades", e);
        } catch (Exception e) {
            mostrarFallo(model, "errorMessage", "No se pudieron cargar las entidades. Inténtalo de nuevo más tarde.", "cargar las entidades", e);
        }

        model.addAttribute("entidades", new Pagina<Object>(List.of(),0,0,0));
        return "donante/entidades";
    }

    @GetMapping("/donaciones")
    public String donaciones(
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "size", required = false) Integer size,
            @RequestParam(name = "estado", required = false) String estado,
            @RequestParam(name = "categoria", required = false) Long categoriaId,
            @RequestParam(name = "subcategoria", required = false) Long subcategoriaId,
            HttpSession session,
            Model model
    ) {
        Long donanteIdSess = (Long) session.getAttribute("userId");
        int pageD = page != null ? page : 0;
        int sizeD = size != null ? size : 9;

        String estadoDonacion = estado == null || estado.isBlank() ? "todos" : estado;
        String categoria = categoriaId == null ? "" : String.valueOf(categoriaId);
        try {
            var subcategoriasFiltro = donanteService.findFiltroSubcategorias(categoriaId);
            Long subcategoriaValida = subcategoriaId != null && subcategoriasFiltro.stream().anyMatch(o -> o.valor().equals(String.valueOf(subcategoriaId))) ? subcategoriaId : null;
            var misDonaciones = donanteService.findMisDonaciones(donanteIdSess, estado, categoriaId, subcategoriaValida, pageD, sizeD);

            model.addAttribute("donaciones", misDonaciones.elementos());
            model.addAttribute("donacionesPage", misDonaciones);
            model.addAttribute("donacionesWindow", donanteService.pageWindow(misDonaciones.numeroPag(), misDonaciones.totalPag()));
            model.addAttribute("currentPage", misDonaciones.numeroPag());
            model.addAttribute("currentSize", misDonaciones.tamanoPag());
            model.addAttribute("filtros", java.util.Map.of(
                    "estado", estadoDonacion,
                    "categoria", categoria,
                    "subcategoria", subcategoriaValida == null ? "" : String.valueOf(subcategoriaValida)
            ));
            model.addAttribute("estados", donanteService.findFiltroEstados());
            model.addAttribute("categorias", donanteService.findFiltroCategorias());
            model.addAttribute("subcategorias", subcategoriasFiltro);

            if(!homeService.healtCheckMedia())
                model.addAttribute("warningMessage", "El servicio de medios no está disponible.");

            return "donante/donaciones";
        } catch (ServerDownException e) {
            mostrarFallo(model, "warningMessage", "No se pudieron cargar tus donaciones. Inténtalo de nuevo más tarde.", "cargar las donaciones", e);
        } catch (Exception e) {
            mostrarFallo(model, "errorMessage", "No se pudieron cargar tus donaciones. Inténtalo de nuevo más tarde.", "cargar las donaciones", e);
        }

        model.addAttribute("donaciones", List.of());
        model.addAttribute("donacionesPage", null);
        model.addAttribute("donacionesWindow", List.of());
        model.addAttribute("currentPage", 0);
        model.addAttribute("currentSize", 0);
        model.addAttribute("filtros", java.util.Map.of("estado", estadoDonacion, "categoria", categoria, "subcategoria", ""));
        model.addAttribute("estados", List.of());
        model.addAttribute("categorias", List.of());
        model.addAttribute("subcategorias", List.of());

        return "donante/donaciones";
    }

    @GetMapping("/perfil")
    public String perfil(HttpSession session, Model model) {
        Long donanteIdPerfil = (Long) session.getAttribute("userId");
        boolean warning = false;
        boolean error = false;

        try {
            model.addAttribute("contactosBase", "/donante/perfil/contactos");
            var destinatario = contactoService.findContactos(donanteIdPerfil);
            model.addAttribute("destinatario", destinatario);
            model.addAttribute("mediosDisponibles", contactoService.mediosDisponibles(destinatario));
        } catch (ServerDownException e) {
            model.addAttribute("destinatario", null);
            model.addAttribute("mediosDisponibles", List.of());
            warning = true;
            mostrarFallo(model, "warningMessage", "No se pudieron cargar tus medios de contacto. Inténtalo de nuevo más tarde.", "cargar los medios de contacto", e);
        } catch (Exception e) {
            model.addAttribute("destinatario", null);
            model.addAttribute("mediosDisponibles", List.of());
            error = true;
            mostrarFallo(model, "errorMessage", "No se pudieron cargar tus medios de contacto. Inténtalo de nuevo más tarde.", "cargar los medios de contacto", e);
        }

        try {
            model.addAttribute("impacto", donanteService.findMetricas(donanteIdPerfil));
        } catch (ServerDownException e) {
            model.addAttribute("impacto", null);
            warning = true;
            mostrarFallo(model, "warningMessage", "No se pudieron cargar las métricas del donante. Inténtalo de nuevo más tarde.", "cargar las métricas del donante", e);
        } catch (Exception e) {
            model.addAttribute("impacto", null);
            error = true;
            mostrarFallo(model, "errorMessage", "No se pudieron cargar las métricas del donante. Inténtalo de nuevo más tarde.", "cargar las métricas del donante", e);
        }

        return "donante/perfil";
    }

    @GetMapping
    public String donante(HttpSession session, Model model) {
        if (session.getAttribute("user") == null) return "redirect:/acceso/login?error";

        String nombre = (String) session.getAttribute("donanteNombre");
        DonanteResponse donante = (DonanteResponse) session.getAttribute("donante");

        if (nombre == null && donante != null) {
            nombre = Objects.equals(donante.tipoDonante(), "HUMANO")
                    ? donante.nombre() + (donante.apellido() != null && !"-".equals(donante.apellido()) ? " " + donante.apellido() : "")
                    : donante.razonSocial();
        }

        if (nombre == null) {
            String userName = (String) session.getAttribute("userName");
            nombre = (userName != null && !userName.isBlank()) ? userName : "Donante";
        }

        model.addAttribute("donante", nombre);

        try {
	        assert donante != null;
	        List<CamionDTO> camiones = ubicacionesService.getPedidos(donante);

            session.setAttribute("camionesId", camiones.stream().map(CamionDTO::id).toList());
            model.addAttribute("camiones", camiones);
            model.addAttribute("casas", ubicacionesService.getBeneficiarios(camiones));
            return "donante/inicio";
        } catch (ServerDownException e) {
            mostrarFallo(model, "warningMessage", "No se pudieron cargar los datos del panel. Inténtalo de nuevo más tarde.", "cargar el panel del donante", e);
        } catch (Exception e) {
            mostrarFallo(model, "errorMessage", "No se pudieron cargar los datos del panel. Inténtalo de nuevo más tarde.", "cargar el panel del donante", e);
        }

        session.setAttribute("camionesId", List.of());
        model.addAttribute("camiones", List.of());
        model.addAttribute("casas", List.of());
        return "donante/inicio";

    }

    @GetMapping("/camiones/posiciones")
    @ResponseBody
    public List<UbicacionDTO> posiciones(HttpSession session) {
        @SuppressWarnings("unchecked")
        List<Long> ids = (List<Long>) session.getAttribute("camionesId");
        if (ids == null || ids.isEmpty()) return List.of();

        return ubicacionesService.updateUbicaciones(ids);
    }

    @GetMapping("/imagenes/{id}")
    public ResponseEntity<byte[]> imagen(@PathVariable String id) {
        return donanteService.getImagen(id);
    }

    private String causa(Exception exception) {
        Throwable cause = exception;
        while (cause.getCause() != null && cause.getCause() != cause) cause = cause.getCause();
        return cause.getMessage() == null || cause.getMessage().isBlank()
                ? "Ocurrió un error al cargar la información." : cause.getMessage();
    }

    private void mostrarFallo(Model model, String atributo, String mensaje, String operacion, Exception exception) {
        if (exception instanceof ServerDownException) {
            log.warn("No se pudo {}: {}", operacion, causa(exception), exception);
        } else {
            log.error("No se pudo {}: {}", operacion, causa(exception), exception);
        }
        if (!model.containsAttribute("warningMessage") && !model.containsAttribute("errorMessage")) {
            model.addAttribute(atributo, mensaje);
        }
    }
}
