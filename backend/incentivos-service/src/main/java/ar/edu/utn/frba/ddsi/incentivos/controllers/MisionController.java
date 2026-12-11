package ar.edu.utn.frba.ddsi.incentivos.controllers;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import org.springframework.security.access.prepost.PreAuthorize;
import ar.edu.utn.frba.ddsi.incentivos.dto.MisionResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.MisionesDonanteResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.MisionesCompletadasResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.Pagina;
import ar.edu.utn.frba.ddsi.incentivos.dto.ResumenDonanteDTO;
import ar.edu.utn.frba.ddsi.incentivos.services.MisionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/incentivos-service")
public class MisionController {
    private final MisionService misionService;

    public MisionController(MisionService misionService) {
        this.misionService = misionService;
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @GetMapping("/incentivos/{id}/misiones")
    public MisionesDonanteResponse obtenerMisiones(@PathVariable Long id) {
        return misionService.obtenerMisiones(id);
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @GetMapping("/incentivos/{id}/mision-actual")
    public MisionResponse misionActual(@PathVariable Long id){
        return misionService.misionActual(id);
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @GetMapping("/incentivos/{id}/misiones-completadas")
    public List<MisionesCompletadasResponse> obtenerMisionesCompletadas(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int pagina,
            @RequestParam(defaultValue = "10") int tamano){
        return misionService.buscarMisionesCompletadas(id);
    }

    // lo consume el workflow de ranking de n8n con su token de servicio. periodo en formato
    // yyyy-MM (ej: 2026-11); sin periodo es el mes anterior, el que se cierra
    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @GetMapping("/misiones/resumen-mensual")
    public List<ResumenDonanteDTO> resumenMensual(
            @RequestParam(required = false) YearMonth periodo) {
        return misionService.getResumenMensual(periodo != null ? periodo : YearMonth.now().minusMonths(1));
    }


}
