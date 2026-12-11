package ar.edu.utn.frba.ddsi.logistica.controllers;

import ar.edu.utn.frba.ddsi.commons.PageableValidator;
import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BadRequestException;
import org.springframework.security.access.prepost.PreAuthorize;
import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.filtro.UbicacionFiltro;
import ar.edu.utn.frba.ddsi.logistica.dto.ubicacion.UbicacionResponse;
import ar.edu.utn.frba.ddsi.logistica.events.dto.UbicacionRequestDTO;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.UbicacionCamion;
import ar.edu.utn.frba.ddsi.logistica.services.UbicacionService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/logistica-service/ubicacion")
@AllArgsConstructor
public class UbicacionController {

    private final UbicacionService ubicacionService;

    @PreAuthorize(ReglasAcceso.CHOFER)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void recibirUbicacion(@RequestBody UbicacionRequestDTO request) {
        validar(request);
        ubicacionService.registrarUbicacion(request);
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping
    public Pagina<UbicacionResponse> obtenerUltimas(
            @ModelAttribute UbicacionFiltro filtro,
            Pageable pageable
    ) {
        return ubicacionService.obtenerUltimasUbicaciones(filtro, PageableValidator.validar(pageable));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/{camionId}")
    public UbicacionCamion obtenerUltima(@PathVariable String camionId) {
        return ubicacionService.obtenerUltimaUbicacion(camionId);
    }

    // el gps o la app del chofer pueden mandar basura: una coordenada fuera de rango
    // deja al camion en cualquier lado del mapa del dashboard
    void validar(UbicacionRequestDTO req) {
        if (req.camionId() == null || req.camionId().isBlank())
            throw new BadRequestException("se debe especificar el camion");
        if (req.latitud() == null || req.latitud() < -90 || req.latitud() > 90)
            throw new BadRequestException("la latitud debe estar entre -90 y 90");
        if (req.longitud() == null || req.longitud() < -180 || req.longitud() > 180)
            throw new BadRequestException("la longitud debe estar entre -180 y 180");
        if (req.velocidad() != null && req.velocidad() < 0)
            throw new BadRequestException("la velocidad no puede ser negativa");
    }
}
