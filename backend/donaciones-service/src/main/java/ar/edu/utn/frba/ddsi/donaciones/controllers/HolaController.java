package ar.edu.utn.frba.ddsi.donaciones.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// endpoint simple que pide la entrega 1 (requerimiento de implementacion 7). Es publico:
// sirve para chequear rapido que el servicio esta levantado
@RestController
public class HolaController {

    public static final String MENSAJE = "Hola desde el servicio de Donaciones.";

    @GetMapping({"/", "/hola"})
    public String hola() {
        return MENSAJE;
    }
}
