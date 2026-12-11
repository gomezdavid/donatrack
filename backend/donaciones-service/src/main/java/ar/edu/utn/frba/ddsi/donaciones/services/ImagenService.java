package ar.edu.utn.frba.ddsi.donaciones.services;

import org.springframework.web.multipart.MultipartFile;

public interface ImagenService {

	String create(MultipartFile file);

	org.springframework.http.ResponseEntity<byte[]> getImagen(String mediaId);

	void delete(String mediaId);

	String createForEstadoSubdonacion(Long id, MultipartFile file);

	org.springframework.http.ResponseEntity<byte[]> getImagenBySubDonacion(Long id);

	// fotos que subio la entidad al confirmar la recepcion, en el orden en que las subio
	java.util.List<String> getFotosEntrega(Long subDonacionId);

	org.springframework.http.ResponseEntity<byte[]> getFotoEntrega(Long subDonacionId, int indice);
}
