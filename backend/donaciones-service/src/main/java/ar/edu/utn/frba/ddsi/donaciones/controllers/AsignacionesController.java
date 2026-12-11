package ar.edu.utn.frba.ddsi.donaciones.controllers;


import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.commons.PageableValidator;
import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.ParametrosMatchmakingRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.ParametrosMatchmakingResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.RankingResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.TipoAlgoritmo;
import ar.edu.utn.frba.ddsi.donaciones.services.AsignacionesService;
import ar.edu.utn.frba.ddsi.donaciones.services.ParametrosMatchmakingService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/asignaciones")
@PreAuthorize(ReglasAcceso.ADMIN)
public class AsignacionesController {

    private final AsignacionesService service;
    private final ParametrosMatchmakingService parametrosService;

    @GetMapping
    public Pagina<RankingResponse> findAll(
            Pageable pageable
    ) {
        return service.findAll(PageableValidator.validar(pageable));
    }

    @GetMapping("/algoritmos")
    public List<TipoAlgoritmo> getAlgoritmos() {
        return service.getAlgoritmos();
    }
    @GetMapping("/subdonaciones/{id}")
    public RankingResponse findBySubDonacion(
            @PathVariable Long id,
            Pageable pageable
    ) {
        return service.findBySubDonacionId(id, PageableValidator.validar(pageable));
    }

    // pesos a1, a2, a3 y factor alfa de los algoritmos (solo admin, como toda la clase)
    @GetMapping("/parametros")
    public ParametrosMatchmakingResponse getParametros() {
        return parametrosService.obtener();
    }

    @PutMapping("/parametros")
    public ParametrosMatchmakingResponse actualizarParametros(
            @RequestBody ParametrosMatchmakingRequest request,
            Principal principal
    ) {
        return parametrosService.actualizar(request, principal != null ? principal.getName() : null);
    }

    @PostMapping("/matchmaking")
    public void ejecutarMatchmaking() {
        service.realizarMatchmaking();
    }

    @PostMapping("/matchmaking/{id}")
    public RankingResponse ejecutarMatchmakingEspecifico(
            @PathVariable Long id,
            Pageable pageable
    ) {
        return service.realizarMatchmakingEspecifico(id, pageable);
    }
}





