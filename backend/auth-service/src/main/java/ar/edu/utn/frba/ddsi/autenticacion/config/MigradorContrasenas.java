package ar.edu.utn.frba.ddsi.autenticacion.config;

import ar.edu.utn.frba.ddsi.autenticacion.models.entities.ContrasenaHandler;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.repositories.UsuariosRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// hasta la entrega 6 las contraseñas se guardaban en texto plano. Al arrancar pasamos a bcrypt
// las que todavia no son un hash, asi las bases que ya tenia cada uno siguen andando con la
// misma clave (corre antes que el seeder del admin)
@Component
@Order(0)
@RequiredArgsConstructor
public class MigradorContrasenas implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(MigradorContrasenas.class);

    private final UsuariosRepository usuariosRepository;
    private final ContrasenaHandler contrasenas;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<Usuario> pendientes = usuariosRepository.findAll().stream()
                .filter(usuario -> usuario.getContrasena() != null && !ContrasenaHandler.esHash(usuario.getContrasena()))
                .toList();
        if (pendientes.isEmpty()) return;

        pendientes.forEach(usuario -> usuario.setContrasena(contrasenas.hashear(usuario.getContrasena())));
        usuariosRepository.saveAll(pendientes);
        log.info("[MigradorContrasenas] pase a bcrypt la contraseña de {} usuario(s)", pendientes.size());
    }
}
