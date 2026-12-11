package ar.edu.utn.frba.ddsi.incentivos.controllers;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import org.springframework.security.access.prepost.PreAuthorize;
import ar.edu.utn.frba.ddsi.incentivos.dto.Pagina;
import ar.edu.utn.frba.ddsi.incentivos.dto.RankingRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.RankingResponse;
import ar.edu.utn.frba.ddsi.incentivos.services.RankingService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/incentivos-service")
public class RankingController {

    private final RankingService rankingService;

    public RankingController(RankingService rankingService) {
        this.rankingService = rankingService;
    }
    // ranking
    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/ranking/actual")
    public RankingResponse rankingActual(){
        return rankingService.rankingActual();
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/ranking/historial")
    public Page<RankingResponse> rankingHistorial(
            @PageableDefault(size = 10) Pageable pageable) {

        return rankingService.rankingHistorial(pageable);
    }

    // meses con ranking para elegir en el panel (el ultimo mes cerrado + los persistidos)
    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/ranking/periodos")
    public List<YearMonth> periodos() {
        return rankingService.periodosDisponibles();
    }

    // ranking de un mes puntual, formato yyyy-MM (ej: 2026-09)
    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/ranking/{periodo}")
    public RankingResponse rankingDelPeriodo(@PathVariable YearMonth periodo) {
        return rankingService.rankingDelPeriodo(periodo);
    }

    // el workflow de n8n manda el ranking del mes ya calculado y queda guardado (reemplaza si ya habia)
    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @PostMapping("/ranking/{periodo}")
    public RankingResponse guardarRanking(@PathVariable YearMonth periodo, @RequestBody RankingRequest request) {
        return rankingService.guardarRanking(periodo, request);
    }
}
