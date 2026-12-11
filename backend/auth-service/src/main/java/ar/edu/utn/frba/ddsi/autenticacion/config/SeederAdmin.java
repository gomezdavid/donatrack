package ar.edu.utn.frba.ddsi.autenticacion.config;

import ar.edu.utn.frba.ddsi.autenticacion.models.entities.ContrasenaHandler;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.repositories.UsuariosRepository;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;

// el seeder del admin estaba en donaciones y se perdio al migrar los usuarios a auth.
// sin un administrador no hay forma de entrar al panel: el alta de usuarios pide token
// y el registro publico solo crea donantes y entidades. Si no hay ningun admin activo
// creamos uno con los datos de la configuracion (DONATRACK_ADMIN_USERNAME / DONATRACK_ADMIN_PASSWORD).
// la clave no tiene valor por defecto: si no esta configurada no se crea nada (no queremos un
// admin con una clave conocida por todos en el deploy) y se guarda con bcrypt como las demas
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "donatrack.seed.admin", havingValue = "true", matchIfMissing = true)
public class SeederAdmin implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SeederAdmin.class);

    private final UsuariosRepository usuariosRepository;
    private final ContrasenaHandler contrasenas;

    @Value("${donatrack.admin.username:admin}")
    private String username;

    @Value("${donatrack.admin.password:}")
    private String contrasena;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuariosRepository.existsByRolAndActivoTrue(Rol.ADMINISTRADOR)) return;

        if (contrasena == null || contrasena.isBlank()) {
            log.warn("[SeederAdmin] no hay ningun administrador y falta DONATRACK_ADMIN_PASSWORD, no creo ninguno");
            return;
        }

        if (usuariosRepository.existsByUsernameAndActivoTrue(username)) {
            log.warn("[SeederAdmin] no hay administradores pero el usuario {} ya existe con otro rol, no lo toco", username);
            return;
        }

        usuariosRepository.save(Usuario.builder()
                .username(username)
                .contrasena(contrasenas.hashear(contrasena))
                .rol(Rol.ADMINISTRADOR)
                .permisos(new ArrayList<>())
                .build());
        log.info("[SeederAdmin] no habia ningun administrador, cree el usuario {}", username);
    }
}
