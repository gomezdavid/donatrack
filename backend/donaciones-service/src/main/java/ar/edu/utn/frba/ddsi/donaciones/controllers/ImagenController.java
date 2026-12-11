package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.donaciones.services.ImagenService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/imagenes")
@RequiredArgsConstructor
public class ImagenController {
	private final ImagenService service;

	@PreAuthorize(ReglasAcceso.ADMIN_O_ENTIDAD)
	@PostMapping(path = "/estados/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public String subirImagenEstadoSubDonacion(
			@PathVariable Long id,
			@RequestParam("file") MultipartFile file
	) {
		return service.createForEstadoSubdonacion(id, file);
	}

	@PreAuthorize(ReglasAcceso.ADMIN)
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public String subir(@RequestParam("file") MultipartFile file) {
		return service.create(file);
	}

	@PreAuthorize(ReglasAcceso.AUTENTICADO)
	@GetMapping("/{id}")
	public ResponseEntity<byte[]> obtener(@PathVariable String id) {
		return service.getImagen(id);
	}

	@PreAuthorize(ReglasAcceso.AUTENTICADO)
	@GetMapping("/subdonaciones/{id}")
	public ResponseEntity<byte[]> obtenerSubDonacion(@PathVariable Long id) {
		return service.getImagenBySubDonacion(id);
	}

	// ids de las fotos que subio la entidad al recibir la donacion (la cantidad arma la galeria)
	@PreAuthorize(ReglasAcceso.AUTENTICADO)
	@GetMapping("/subdonaciones/{id}/fotos")
	public List<String> fotosEntrega(@PathVariable Long id) {
		return service.getFotosEntrega(id);
	}

	@PreAuthorize(ReglasAcceso.AUTENTICADO)
	@GetMapping("/subdonaciones/{id}/fotos/{indice}")
	public ResponseEntity<byte[]> fotoEntrega(@PathVariable Long id, @PathVariable int indice) {
		return service.getFotoEntrega(id, indice);
	}
}
