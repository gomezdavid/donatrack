package ar.edu.utn.frba.ddsi.webclient.scopes;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.RegisterBeneficiario;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.RegisterDonante;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.RegistroGoogle;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioRequest;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@SessionScope
@Getter
@Setter
@NoArgsConstructor
public class AccesoScope {
	private RegisterDonante      donData = new RegisterDonante();
	private RegisterBeneficiario benData = new RegisterBeneficiario();
	// quien vino de "entrar con google" sin cuenta: null en el registro comun
	private RegistroGoogle       google;

	public DonanteRequestCreate toHumanoRequest() {
		return new DonanteRequestCreate(
				donData.nombre(),
				donData.apellido(),
				donData.fechaNacimiento(),
				donData.genero(),
				null, null, null,
				"HUMANO",
				mail(donData.mail()),
				donData.documentoHumano(),
				toDireccionRequest(donData.provincia(), donData.direccion()),
				usuario(donData.usuario()),
				false
		);
	}

	public DonanteRequestCreate toJuridicoRequest() {
		return new DonanteRequestCreate(
				null, null, null, null,
				donData.razonSocial(),
				toEnum(donData.tipoOrganizacion()),
				toEnum(donData.rubro()),
				"JURIDICO",
				mail(donData.mail()),
				donData.documentoJuridico(),
				toDireccionRequest(donData.provincia(), donData.direccion()),
				usuario(donData.usuario()),
				false
		);
	}

	public BeneficiarioRequestCreate toBeneficiarioRequest(){
		return new BeneficiarioRequestCreate(
				toEnum(benData.tipoEntidad()),
				benData.razon(),
				benData.telefono(),
				mail(benData.mail()),
				toDireccionRequest(benData.provincia(), benData.direccion()),
				usuario(benData.usuario()),
				benData.coordenada()
		);
	}

	public void clearRegistroDonante() {
		donData = google == null ? new RegisterDonante() : donanteDeGoogle();
	}
	public void clearRegistroBeneficiario() {
		benData = google == null ? new RegisterBeneficiario() : beneficiarioDeGoogle();
	}

	// los dos formularios arrancan con lo que dio google, asi puede elegir si es donante o entidad
	public void empezarRegistroGoogle(String mail, String nombre, String apellido) {
		google  = new RegistroGoogle(mail, nombre, apellido, contrasenaAlAzar());
		donData = donanteDeGoogle();
		benData = beneficiarioDeGoogle();
	}

	public void terminarRegistroGoogle() {
		google  = null;
		donData = new RegisterDonante();
		benData = new RegisterBeneficiario();
	}

	private RegisterDonante donanteDeGoogle() {
		return new RegisterDonante(
				"humano", google.nombre(), google.apellido(), null, null, null,
				null, null, google.mail(), null, null, null,
				null, new UsuarioRequest(google.mail(), "")
		);
	}

	private RegisterBeneficiario beneficiarioDeGoogle() {
		return new RegisterBeneficiario(null, null, null, google.mail(), null, new UsuarioRequest(google.mail(), ""), null, null);
	}

	// con google el mail es el que verifico google aunque toquen el formulario
	private String mail(String delFormulario) {
		return google == null ? delFormulario : google.mail();
	}

	private UsuarioRequest usuario(UsuarioRequest delFormulario) {
		return google == null ? delFormulario : new UsuarioRequest(google.mail(), google.contrasena());
	}

	private static String contrasenaAlAzar() {
		byte[] bytes = new byte[18];
		new SecureRandom().nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private static final Pattern CALLE_ALTURA = Pattern.compile("^(.*?)\\s+(\\d{1,9})$");

	private DireccionRequest toDireccionRequest(String provincia, String direccion) {
		if(provincia == null || direccion == null)
			return new DireccionRequest("provErr", "callErr", 0L);

		String provNorm = provincia.replaceAll("[^\\p{L}\\s]", "").trim().replaceAll("\\s+", " ");
		String dirNorm  = direccion.replaceAll("[^\\p{L}\\p{N}\\s]", "").trim().replaceAll("\\s+", " ");

		String calle = dirNorm;
		Long altura = null;

		Matcher m = CALLE_ALTURA.matcher(dirNorm);
		if (m.matches()) {
			calle  = m.group(1).trim();
			altura = Long.valueOf(m.group(2));
		}

		return new DireccionRequest(provNorm, calle, altura);
	}

	public String toEnum(String value) {
		if (value == null || value.isBlank())
			return null;
		String normalized = value.trim();
		if (!normalized.matches("[a-zA-Z][a-zA-Z0-9_]*"))
			return null;
		return normalized;
	}
}
