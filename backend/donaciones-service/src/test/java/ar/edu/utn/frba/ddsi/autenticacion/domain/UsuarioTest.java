package ar.edu.utn.frba.ddsi.autenticacion.domain;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Contacto;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.TipoContacto;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;


public class UsuarioTest {

    private static final String alfabeto = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String numerico = "0123456789";
    private static final String alfanumerico = alfabeto + numerico + ".-";

    private static final Integer length = 20;
    private static final Integer repeticiones = 200;

    @BeforeEach
    void SetUp(){}

    @Test
    void creacionUsuarioNew(){
        // el id es el que le da auth al crearlo
        Usuario user = new Usuario(null, "usuario", "contraseña", new ArrayList<>(), Rol.DONANTE);

        assertNotNull(user);
        assertEquals("usuario",    user.getUsername());
        assertEquals("contraseña", user.getContrasena());
        assertNull(user.getId());
    }

    @Test
    void creacionUsuarioBuilder(){
        Usuario user = Usuario
                .builder()
                .username("usuario")
                .contrasena("contraseña")
                .build();

        assertNotNull(user);
        assertEquals("usuario",    user.getUsername());
        assertEquals("contraseña", user.getContrasena());
        assertNull(user.getId());
    }

    @Test
    void setDatoUsuario(){
        Usuario user = Usuario.builder()
                .username("usuario")
                .contrasena("contraseña")
                .permisos(new ArrayList<>())
                .build();

        user.setId(1L);
        user.setUsername("nuevoUsuario");
        user.setContrasena("nuevaContraseña");

        assertEquals(1L, user.getId());
        assertEquals("nuevoUsuario",    user.getUsername());
        assertEquals("nuevaContraseña", user.getContrasena());
    }

    @Test
    void creacionContacto(){
        Contacto contacto = new Contacto(TipoContacto.SMS, "");

        assertNotNull(contacto);
        assertEquals(TipoContacto.SMS, contacto.getTipo());
        assertEquals("", contacto.getIdentificador());
    }

    @Test
    void validacionMail(){
        for (int i = 0; i < repeticiones; i++) {
            Random random = new Random();
            StringBuilder mailBuilder     = new StringBuilder(length);

            for (int j = 0; j < length / 2; j++)
                mailBuilder.append(alfanumerico.charAt(random.nextInt(alfanumerico.length())));
            mailBuilder.append('@');
            for (int j = 0; j < length / 2; j++)
                mailBuilder.append(alfanumerico.charAt(random.nextInt(alfanumerico.length())));
            mailBuilder.append(".com");

            String mail = mailBuilder.toString();

            assertTrue(Contacto.esValido(TipoContacto.EMAIL, mail));
        }
    }

    @Test
    void ValdiarTelefono(){
        for (int i = 0; i < repeticiones; i++) {
            Random random = new Random();
            StringBuilder telBuilder     = new StringBuilder(length);

            telBuilder.append('+');
            for (int j = 0; j < length; j++)
                telBuilder.append(numerico.charAt(random.nextInt(numerico.length())));


            String telefono = telBuilder.toString();

            assertTrue(Contacto.esValido(TipoContacto.SMS, telefono));
            assertTrue(Contacto.esValido(TipoContacto.WHATSAPP, telefono));
        }
    }
}
