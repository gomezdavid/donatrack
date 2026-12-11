package ar.edu.utn.frba.ddsi.donaciones.services.clients;

import ar.edu.utn.frba.ddsi.commons.auth.clients.PrivateServerApiCaller;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.commons.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.UsuarioMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Component
@RequiredArgsConstructor
public class AuthClient {
	private final PrivateServerApiCaller apiCaller;

	@Value("${auth.service.url:http://localhost:8085}")
	private String baseUrl;

	public UsuarioResponse crearUsuario(UsuarioRequest request, Rol rol, List<Permiso> permisos) {
		final String url = baseUrl + "/usuarios";
		UsuarioRequestCreate req = UsuarioMapper.toRequest(request, rol, permisos);

		try {
			return apiCaller.post(URI.create(url), req, UsuarioResponse.class);
		} catch (RuntimeException e) {
			throw new BusinessException(e.getMessage());
		} catch (Exception e) {
			throw new BusinessException("No se puedo crear el usuario");
		}
	}

	public UsuarioResponse getUsuario(Long id) {
		final String url = baseUrl + "/usuarios/" + id;

		try {
			return apiCaller.get(URI.create(url), UsuarioResponse.class);
		} catch (RuntimeException e) {
			throw new ResourceNotFoundException("El usuario especificado no existe");
		}
	}

	public UsuarioResponse getUsuario(String username) {
		final String url = baseUrl + "/usuarios?size=2&username=" + username;

		try {
			Pagina<UsuarioResponse> users = apiCaller.get(URI.create(url), new ParameterizedTypeReference<Pagina<UsuarioResponse>>() {});
			if(users == null || users.elementos().size() != 1)
				throw new ResourceNotFoundException("El usuario no existe o no se pudo determinar");
			return users.elementos().getFirst();
		} catch (RuntimeException e) {
			throw new ResourceNotFoundException("El usuario especificado no existe");
		}
	}

	public Pagina<UsuarioResponse> getUsuarios(List<Long> ids, Pageable pageable) {
		UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl + "/usuarios").queryParam("ids", ids);

		if (pageable != null && pageable.isPaged())
			builder.queryParam("page", pageable.getPageNumber()).queryParam("size", pageable.getPageSize());

		try {
			return apiCaller.get(builder.build().toUri(), new ParameterizedTypeReference<Pagina<UsuarioResponse>>() {});
		} catch (RuntimeException e) {
			throw new ResourceNotFoundException("los usuarios no existen");
		}
	}
}
