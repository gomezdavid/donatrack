package ar.edu.utn.frba.ddsi.incentivos.controllers;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import org.springframework.security.access.prepost.PreAuthorize;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.incentivos.dto.InsigniasResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.VisibilidadInsigniaRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.Pagina;
import ar.edu.utn.frba.ddsi.incentivos.services.InsigniaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/incentivos-service")
public class InsigniaController {
    private final InsigniaService insigniaService;

    public InsigniaController(InsigniaService insigniaService) {
        this.insigniaService = insigniaService;
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @GetMapping("/incentivos/{id}/insignias")
    public List<InsigniasResponse> obtenerInsignias(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int pagina,
            @RequestParam(defaultValue = "10") int tamano){
        return insigniaService.buscarInsignias(id);
    }

    // el donante elige que insignias se ven en su perfil publico
    @PreAuthorize(ReglasAcceso.PROPIO)
    @PutMapping("/incentivos/{id}/insignias/{insigniaId}/visibilidad")
    public InsigniasResponse cambiarVisibilidad(
            @PathVariable Long id,
            @PathVariable Long insigniaId,
            @RequestBody VisibilidadInsigniaRequest request) {
        if (request == null || request.visible() == null)
            throw new BadRequestException("falta indicar si la insignia es visible");
        return insigniaService.cambiarVisibilidad(id, insigniaId, request.visible());
    }
}
