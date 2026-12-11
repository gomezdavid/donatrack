package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.FiltroConsultaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.ResultadoConsultaDTO;
import ar.edu.utn.frba.ddsi.webclient.services.AdminService;
import ar.edu.utn.frba.ddsi.webclient.services.ConsultasGraphQLService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

// /admin/** ya lo cuidan SecurityConfig y AdminRoleInterceptor (solo administradores)
@AllArgsConstructor
@Controller
public class ConsultasAdminController {

    private final ConsultasGraphQLService consultasService;
    private final AdminService adminService;

    @GetMapping("/admin/consultas")
    public String consultas(
            @RequestParam(name = "fuente", required = false) String fuente,
            @RequestParam(name = "columnas", required = false) List<String> columnas,
            @RequestParam(name = "estado", required = false) String estado,
            @RequestParam(name = "fechaDesde", required = false) String fechaDesde,
            @RequestParam(name = "fechaHasta", required = false) String fechaHasta,
            @RequestParam(name = "texto", required = false) String texto,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            Model model
    ) {
        Map<String, Object> pantalla = consultasService.cargarPantalla(
                new FiltroConsultaDTO(fuente, columnas, estado, fechaDesde, fechaHasta, texto, page, size));
        ResultadoConsultaDTO resultado = (ResultadoConsultaDTO) pantalla.get("resultado");

        model.addAllAttributes(pantalla);
        model.addAttribute("ventana", adminService.pageWindow(resultado.numeroPag(), resultado.totalPag()));
        return "admin/consultas";
    }
}
