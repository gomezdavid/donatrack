package ar.edu.utn.frba.ddsi.incentivos.controllers;

import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import org.springframework.security.access.prepost.PreAuthorize;
import ar.edu.utn.frba.ddsi.incentivos.dto.DonanteCreateRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.DonanteResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.EventoDonacionRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.Pagina;
import ar.edu.utn.frba.ddsi.incentivos.services.DonanteService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/incentivos-service")
public class DonanteController {
    private final DonanteService donantesService;

    public DonanteController(DonanteService donanteService) {
        this.donantesService = donanteService;
    }

    // gestion basica de donantes (sincronizacion con donaciones-service)
    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @PostMapping("/donantes")
    @ResponseStatus(HttpStatus.CREATED)
    public DonanteResponse crearDonante(@RequestBody DonanteCreateRequest req){
        if (req.id() == null)
            throw new BadRequestException("el id es obligatorio: es el mismo id del donante en donaciones");
        return donantesService.crearDonante(req);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @GetMapping("/donantes")
    public Page<DonanteResponse> listarDonantes(Pageable pageable) {
        return donantesService.listarDonantes(pageable);
    }

    // evento que llega desde donaciones-service cuando hay actividad del donante
    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @PostMapping("/donantes/{id}/donaciones")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void evento(@PathVariable Long id, @RequestBody EventoDonacionRequest evento) {
        donantesService.registrarEventoDonacion(id, evento);
    }
}
