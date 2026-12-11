package ar.edu.utn.frba.ddsi.logistica.controllers;


import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import org.springframework.security.access.prepost.PreAuthorize;
import ar.edu.utn.frba.ddsi.commons.PageableValidator;
import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaResponse;
import ar.edu.utn.frba.ddsi.logistica.services.RutaService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/rutas")
@AllArgsConstructor
public class RutaController {

    private final RutaService rutaService;

    @PreAuthorize(ReglasAcceso.CHOFER)
    @GetMapping
    public Pagina<RutaResponse> findAll(Pageable pageable) {
        return rutaService.findAll(PageableValidator.validar(pageable));
    }

    @PreAuthorize(ReglasAcceso.CHOFER)
    @GetMapping("/{id}")
    public RutaResponse findById(@PathVariable Long id) {
        return rutaService.findById(id);
    }

    @PreAuthorize(ReglasAcceso.CHOFER)
    @PostMapping("/{id}/iniciar")
    public ResponseEntity<Void> iniciar(@PathVariable Long id) {
        rutaService.iniciarRecorrido(id);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize(ReglasAcceso.CHOFER)
    @PostMapping("/{id}/finalizar")
    public ResponseEntity<Void> finalizar(@PathVariable Long id) {
        rutaService.finalizarRecorrido(id);
        return ResponseEntity.ok().build();
    }
}
