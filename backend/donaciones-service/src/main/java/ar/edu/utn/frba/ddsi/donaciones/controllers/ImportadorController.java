package ar.edu.utn.frba.ddsi.donaciones.controllers;


import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.donaciones.dto.importador.ImportacionConfirmResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.importador.ImportacionFilaDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.importador.PathDTO;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.donaciones.services.ImportadorService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/importador")
@PreAuthorize(ReglasAcceso.ADMIN)
public class ImportadorController {
    private final ImportadorService service;

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void importar(@RequestBody PathDTO archivo){
        validar(archivo);
        service.importarDonantes(archivo);
    }

    @PostMapping("/preview")
    public List<ImportacionFilaDTO> preview(@RequestParam("archivo") MultipartFile archivo) {
        validar(archivo);
        try {
            return service.previsualizar(archivo.getInputStream());
        } catch (IOException e) {
            throw new BadRequestException("No se pudo leer el archivo: " + e.getMessage());
        }
    }

    @PostMapping("/confirmar")
    public ImportacionConfirmResponse confirmar(@RequestBody List<ImportacionFilaDTO> filas) {
        if (filas == null || filas.isEmpty())
            throw new BadRequestException("no hay filas para importar");
        return service.confirmar(filas);
    }

    private void validar(PathDTO archivo) {
        if(archivo.path() == null || archivo.path().isBlank())
            throw new BadRequestException("se debe especificar un archivo");
    }

    private void validar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty())
            throw new BadRequestException("se debe especificar un archivo");
        String nombre = archivo.getOriginalFilename();
        if (nombre == null || !nombre.toLowerCase().endsWith(".csv"))
            throw new BadRequestException("el archivo debe ser un .csv");
    }
}
