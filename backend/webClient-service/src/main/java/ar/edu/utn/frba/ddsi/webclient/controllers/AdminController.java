package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.admin.AsignarDonacionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.admin.CrearDonanteDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.admin.CrearDonacionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.ResultadoImportacionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.importador.ImportacionFilaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionCreateRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionUpdateRequest;
import ar.edu.utn.frba.ddsi.webclient.services.AdminService;
import jakarta.servlet.http.HttpSession;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@AllArgsConstructor
@Controller
public class AdminController {

    private static final String IMPORT_PREVIEW = "importPreview";

    private final AdminService adminService;

    @GetMapping("/admin")
    public String admin(
            @RequestParam(name = "seccion", required = false) String seccion,
            @RequestParam(name = "tipo", required = false) String tipo,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "algoritmo", required = false) String algoritmo,
            @RequestParam(name = "mes", required = false) String mes,
            HttpSession session,
            Model model
    ) {
        model.addAllAttributes(adminService.cargarPanel(seccion, tipo, page, size, q, algoritmo, mes));

        if ("importar".equals(seccion)) {
            List<ImportacionFilaDTO> preview = previewImport(session);
            Pagina<ImportacionFilaDTO> previewPage = adminService.paginarImportPreview(preview, page, size);
            model.addAttribute("importPreview", preview);
            model.addAttribute("importPreviewPage", previewPage);
            model.addAttribute("importPreviewWindow",
                    adminService.pageWindow(previewPage.numeroPag(), previewPage.totalPag()));
        }

        return "admin";
    }

    @GetMapping("/admin/categorias/{id}/subcategorias")
    @ResponseBody
    public List<SubCategoriaResponse> subcategoriasDeCategoria(@PathVariable Long id) {
        return adminService.findSubcategoriasPorCategoria(id);
    }

    @PostMapping("/admin/donantes")
    public String crearDonante(@ModelAttribute CrearDonanteDTO form) {
        try {
            adminService.crearDonante(form);
            return "redirect:/admin?seccion=registrar&exito=registro";
        } catch (Exception e) {
            System.err.println("[AdminController] error al registrar donante: " + e.getMessage());
            return "redirect:/admin?seccion=registrar&error=registro";
        }
    }

    @PostMapping("/admin/donaciones/subdonaciones/{id}/estado")
    public String actualizarEstadoSubDonacion(
            @PathVariable Long id,
            @RequestParam("estado") String estado,
            @RequestParam("razon") String razon,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            HttpSession session
    ) {
        String volver = "redirect:/admin?seccion=depositos&page=" + page + "&size=" + size;

        Object userId = session.getAttribute("userId");
        if (userId == null || razon == null || razon.isBlank())
            return volver + "&error=estado";

        try {
            adminService.actualizarEstadoSubDonacion(
                    id,
                    ((Number) userId).longValue(),
                    estado,
                    razon.trim()
            );
            return volver + "&exito=estado";
        } catch (Exception e) {
            System.err.println("[AdminController] error al actualizar estado de subdonacion " + id + ": " + e.getMessage());
            return volver + "&error=estado";
        }
    }

    @PostMapping("/admin/asignaciones/matchmaking")
    public String ejecutarMatchmaking(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "algoritmo", required = false) String algoritmo
    ) {
        String volver = "redirect:/admin?seccion=asignar&page=" + page + "&size=" + size + algoritmoQuery(algoritmo);
        try {
            adminService.ejecutarMatchmaking();
            return volver + "&exito=matchmaking";
        } catch (Exception e) {
            System.err.println("[AdminController] error al ejecutar matchmaking: " + e.getMessage());
            return volver + "&error=matchmaking";
        }
    }

    @PostMapping("/admin/asignaciones/asignar")
    public String asignar(@ModelAttribute AsignarDonacionDTO form, HttpSession session) {
        int page = form.page() != null ? form.page() : 0;
        int size = form.size() != null ? form.size() : 10;
        String volver = "redirect:/admin?seccion=asignar&page=" + page + "&size=" + size + algoritmoQuery(form.algoritmo());

        Object userId = session.getAttribute("userId");
        if (userId == null || form.pedidoId() == null || form.subDonacionId() == null)
            return volver + "&error=asignacion";

        try {
            adminService.asignar(((Number) userId).longValue(), form.pedidoId(), form.subDonacionId());
            return volver + "&exito=asignacion";
        } catch (Exception e) {
            System.err.println("[AdminController] error al asignar subdonacion " + form.subDonacionId() + ": " + e.getMessage());
            return volver + "&error=asignacion";
        }
    }

    @PostMapping("/admin/importar/preview")
    public String importarPreview(
            @RequestParam("archivo") MultipartFile archivo,
            @RequestParam(name = "size", defaultValue = "10") int size,
            HttpSession session
    ) {
        String volver = "redirect:/admin?seccion=importar&page=0&size=" + size;
        if (archivo == null || archivo.isEmpty())
            return volver + "&error=importar";

        try {
            List<ImportacionFilaDTO> filas =
                    adminService.previewImportacion(archivo.getBytes(), archivo.getOriginalFilename());
            session.setAttribute(IMPORT_PREVIEW, new ArrayList<>(filas));
            return volver + "&exito=preview";
        } catch (Exception e) {
            System.err.println("[AdminController] error al previsualizar importacion: " + e.getMessage());
            return volver + "&error=importar";
        }
    }

    @PostMapping("/admin/importar/confirmar")
    public String importarConfirmar(
            @RequestParam(name = "selected", required = false) List<Integer> selected,
            @RequestParam(name = "todos", defaultValue = "false") boolean todos,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            HttpSession session
    ) {
        String volver = "redirect:/admin?seccion=importar&page=" + page + "&size=" + size;
        List<ImportacionFilaDTO> preview = previewImport(session);
        if (preview.isEmpty())
            return volver + "&error=importar";

        Set<Integer> indices = new HashSet<>(selected != null ? selected : List.of());
        List<ImportacionFilaDTO> seleccionadas = todos
                ? preview
                : preview.stream().filter(f -> indices.contains(f.indice())).toList();
        if (seleccionadas.isEmpty())
            return volver + "&error=seleccion";

        try {
            ResultadoImportacionDTO resultado = adminService.confirmarImportacion(seleccionadas);

            // se sacan de la vista previa solo las filas que se llegaron a importar,
            // si un lote fallo las demas quedan en la lista para reintentar
            Set<Integer> importadas = resultado.importadas().stream()
                    .map(ImportacionFilaDTO::indice)
                    .collect(Collectors.toSet());
            List<ImportacionFilaDTO> restantes = preview.stream()
                    .filter(f -> !importadas.contains(f.indice()))
                    .toList();
            session.setAttribute(IMPORT_PREVIEW, new ArrayList<>(restantes));

            String conteo = "&creados=" + resultado.creados() + "&actualizados=" + resultado.actualizados();
            return resultado.completa()
                    ? volver + "&exito=import" + conteo
                    : volver + "&error=lote" + conteo;
        } catch (Exception e) {
            System.err.println("[AdminController] error al confirmar importacion: " + e.getMessage());
            return volver + "&error=importar";
        }
    }

    @PostMapping("/admin/importar/quitar")
    public String importarQuitar(
            @RequestParam(name = "selected", required = false) List<Integer> selected,
            @RequestParam(name = "todos", defaultValue = "false") boolean todos,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            HttpSession session
    ) {
        String volver = "redirect:/admin?seccion=importar&page=" + page + "&size=" + size;
        List<ImportacionFilaDTO> preview = previewImport(session);
        if (preview.isEmpty())
            return volver + "&error=importar";

        Set<Integer> indices = new HashSet<>(selected != null ? selected : List.of());
        List<ImportacionFilaDTO> restantes = todos
                ? List.of()
                : preview.stream().filter(f -> !indices.contains(f.indice())).toList();
        session.setAttribute(IMPORT_PREVIEW, new ArrayList<>(restantes));
        return volver + "&exito=quitar";
    }

    @PostMapping("/admin/importar/descartar")
    public String importarDescartar(
            @RequestParam(name = "size", defaultValue = "10") int size,
            HttpSession session
    ) {
        session.removeAttribute(IMPORT_PREVIEW);
        return "redirect:/admin?seccion=importar&page=0&size=" + size + "&exito=descartar";
    }

    @PostMapping("/admin/camiones")
    public String crearCamion(
            @RequestParam("usuarioId") Long usuarioId,
            @RequestParam("patente") String patente,
            @RequestParam("capacidadDeVolumen") Double capacidadDeVolumen,
            @RequestParam("altura") Double altura,
            @RequestParam("capacidadDeCarga") Double capacidadDeCarga,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        String volver = "redirect:/admin?seccion=camiones&page=" + page + "&size=" + size;
        try {
            adminService.crearCamion(new CamionCreateRequest(
                    usuarioId, patente, capacidadDeVolumen, altura, capacidadDeCarga));
            return volver + "&exito=camion";
        } catch (Exception e) {
            System.err.println("[AdminController] error al crear camion: " + e.getMessage());
            return volver + "&error=camion";
        }
    }

    @PostMapping("/admin/camiones/{usuarioId}/editar")
    public String editarCamion(
            @PathVariable Long usuarioId,
            @RequestParam("capacidadDeVolumen") Double capacidadDeVolumen,
            @RequestParam("altura") Double altura,
            @RequestParam("capacidadDeCarga") Double capacidadDeCarga,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        String volver = "redirect:/admin?seccion=camiones&page=" + page + "&size=" + size;
        try {
            adminService.actualizarCamion(usuarioId, new CamionUpdateRequest(
                    usuarioId, capacidadDeVolumen, altura, capacidadDeCarga));
            return volver + "&exito=camion";
        } catch (Exception e) {
            System.err.println("[AdminController] error al editar camion " + usuarioId + ": " + e.getMessage());
            return volver + "&error=camion";
        }
    }

    @PostMapping("/admin/camiones/{usuarioId}/eliminar")
    public String eliminarCamion(
            @PathVariable Long usuarioId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        String volver = "redirect:/admin?seccion=camiones&page=" + page + "&size=" + size;
        try {
            adminService.eliminarCamion(usuarioId);
            return volver + "&exito=camion";
        } catch (Exception e) {
            System.err.println("[AdminController] error al eliminar camion " + usuarioId + ": " + e.getMessage());
            return volver + "&error=camion";
        }
    }

    @SuppressWarnings("unchecked")
    private List<ImportacionFilaDTO> previewImport(HttpSession session) {
        Object attr = session.getAttribute(IMPORT_PREVIEW);
        return attr instanceof List<?> lista ? (List<ImportacionFilaDTO>) lista : List.of();
    }


    // TODO: en caso de fallo que no borre todos los datos
    @PostMapping(value = "/admin/donaciones", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public String crearDonacion(
            @ModelAttribute CrearDonacionDTO form,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        String volver = "redirect:/admin?seccion=depositos&page=" + page + "&size=" + size;
        try {
            adminService.crearDonacion(form);
            return volver + "&exito=donacion";
        } catch (Exception e) {
            System.err.println("[AdminController] error al crear donacion: " + e.getMessage());
            return volver + "&error=donacion";
        }
    }
    private String algoritmoQuery(String algoritmo) {
        return (algoritmo == null || algoritmo.isBlank()) ? "" : "&algoritmo=" + algoritmo;
    }
}
