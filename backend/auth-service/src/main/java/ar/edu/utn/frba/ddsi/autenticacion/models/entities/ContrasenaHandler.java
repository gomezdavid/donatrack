package ar.edu.utn.frba.ddsi.autenticacion.models.entities;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

// las contraseñas se guardan con bcrypt, nunca en texto plano. Las viejas que quedaron sin
// hashear se migran al arrancar (config/MigradorContrasenas); si igual aparece alguna (por
// ejemplo cargada a mano en la base) se acepta una vez y queda hasheada en ese login
@Component
@RequiredArgsConstructor
public class ContrasenaHandler {
	private final PasswordEncoder encoder;

	public String hashear(String contrasena) {
		return encoder.encode(contrasena);
	}

	// todos los hashes de bcrypt empiezan con $2 ($2a$, $2b$, $2y$)
	public static boolean esHash(String guardada) {
		return guardada != null && guardada.startsWith("$2");
	}

	// si coincide y estaba en texto plano, la deja hasheada en el usuario (el que llama la guarda)
	public boolean verificar(String ingresada, Usuario usuario) {
		String guardada = usuario.getContrasena();
		if (ingresada == null || guardada == null)
			return false;

		if (esHash(guardada))
			return encoder.matches(ingresada, guardada);

		boolean iguales = MessageDigest.isEqual(
				guardada.getBytes(StandardCharsets.UTF_8),
				ingresada.getBytes(StandardCharsets.UTF_8)
		);
		if (iguales)
			usuario.setContrasena(hashear(ingresada));
		return iguales;
	}
}
