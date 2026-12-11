package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.LoginRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.AuthResponseDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.GoogleLoginDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.GoogleLoginRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.webclient.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.mappers.AccesoMapper;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ServerApiCaller;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AccessService {
    private final ServerApiCaller serverApiCaller;
	private final ClientApiCaller clientApiCaller;

	public final List<String> PROVINCIAS = List.of(
			"Ciudad Autónoma de Buenos Aires", "Neuquén", "San Luis", "Santa Fe", "La Rioja", "Catamarca", "Tucumán", "Chaco", "Formosa", "Santa Cruz", "Chubut", "Mendoza", "Entre Ríos", "San Juan", "Jujuy", "Santiago del Estero",
			"Río Negro", "Corrientes", "Misiones", "Salta", "Córdoba", "Buenos Aires", "La Pampa", "Tierra del Fuego, Antártida e Islas del Atlántico Sur"
	);

	@Value("${donaciones.service.url}")
    private String donacionesUrl;

    @Value("${auth.service.url}")
    private String authServiceUrl;

    public AuthResponseDTO login(LoginRequest request)
    {
            URI uri = UriComponentsBuilder
                    .fromUriString(authServiceUrl)
                    .path("/auth/login")
                    .build()
                    .toUri();

            return serverApiCaller.postWithoutServiceToken(uri, AccesoMapper.toApiRequest(request),AuthResponseDTO.class);
    }

	// el codigo que mando google se lo pasamos a auth, que es el que tiene el secreto y lo canjea
	public GoogleLoginDTO loginGoogle(String code, String redirectUri) {
		URI uri = UriComponentsBuilder
				.fromUriString(authServiceUrl)
				.path("/auth/google")
				.build()
				.toUri();

		return serverApiCaller.postWithoutServiceTokenKeepingErrors(uri, new GoogleLoginRequest(code, redirectUri), GoogleLoginDTO.class);
	}

	public BeneficiarioResponse getBeneficiario(Long id) {
		try {
			URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
					.path("/beneficiarios/" + id)
					.build().toUri();

			return clientApiCaller.get(uri, BeneficiarioResponse.class);
		} catch (ServerDownException e) {
			throw e;
		} catch (Exception e) {
			throw new BadRequestException(e.getMessage());
		}
	}

	public DonanteResponse getDonante(Long id) {
		try {
			URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
					.path("/donantes/" + id)
					.build().toUri();

			return clientApiCaller.get(uri, DonanteResponse.class);
		} catch (ServerDownException e) {
			throw e;
		} catch (Exception e) {
			throw new BadRequestException(e.getMessage());
		}
	}

	public DonanteResponse register(DonanteRequestCreate request) {
		try {
			URI uri = UriComponentsBuilder
					.fromUriString(donacionesUrl)
					.path("/donantes")
					.build()
					.toUri();

			return serverApiCaller.post(uri, request, DonanteResponse.class);
		} catch (ServerDownException e) {
			throw e;
		} catch (Exception e) {
			throw new BadRequestException(e.getMessage());
		}
	}

	public BeneficiarioResponse register(BeneficiarioRequestCreate request) {
		try {
			URI uri = UriComponentsBuilder
					.fromUriString(donacionesUrl)
					.path("/beneficiarios")
					.build()
					.toUri();

			return serverApiCaller.post(
					uri,
					request,
					BeneficiarioResponse.class
			);
		} catch (ServerDownException e) {
			throw e;
		} catch (Exception e) {
			throw new BadRequestException(e.getMessage());
		}
	}

	public List<String> getTiposEntidad() {
		try {
			URI uri = UriComponentsBuilder
					.fromUriString(donacionesUrl)
					.path("/beneficiarios/tipos")
					.build()
					.toUri();

			return serverApiCaller.get(uri, new ParameterizedTypeReference<List<String>>(){});
		} catch (ServerDownException e) {
			System.out.println(e.getMessage());
			throw e;
		} catch (Exception e) {
			System.out.println(e);
			throw new BadRequestException(e.getMessage());
		}
	}

	public List<String> getTiposOrganizacion() {
		try {
			URI uri = UriComponentsBuilder
					.fromUriString(donacionesUrl)
					.path("/donantes/organizaciones")
					.build()
					.toUri();

			return serverApiCaller.get(uri, new ParameterizedTypeReference<List<String>>(){});
		} catch (ServerDownException e) {
			throw e;
		} catch (Exception e) {
			throw new BadRequestException(e.getMessage());
		}
	}

	public List<String> getRubros() {
		try {
			URI uri = UriComponentsBuilder
					.fromUriString(donacionesUrl)
					.path("/donantes/rubros")
					.build()
					.toUri();

			return serverApiCaller.get(uri, new ParameterizedTypeReference<List<String>>(){});
		} catch (Exception e) {
			throw new BadRequestException(e.getMessage());
		}
	}
}
