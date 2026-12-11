package ar.edu.utn.frba.ddsi.incentivos.controllers;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.incentivos.dto.DestacadosResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.PerfilPublicoResponse;
import ar.edu.utn.frba.ddsi.incentivos.services.InsigniaService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// datos que se muestran en las paginas publicas del cliente web (lo pide con su token de servicio):
// la categoria es publica junto al nombre y de las insignias solo las que el donante hizo visibles
@RestController
@RequestMapping("/incentivos-service/publico")
public class PerfilPublicoController {
    private final InsigniaService insigniaService;

    public PerfilPublicoController(InsigniaService insigniaService) {
        this.insigniaService = insigniaService;
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/donantes/{id}")
    public PerfilPublicoResponse perfil(@PathVariable Long id) {
        return insigniaService.perfilPublico(id);
    }

    // top 3 del ultimo ranking mensual, para la landing
    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/destacados")
    public DestacadosResponse destacados() {
        return insigniaService.destacados();
    }
}
