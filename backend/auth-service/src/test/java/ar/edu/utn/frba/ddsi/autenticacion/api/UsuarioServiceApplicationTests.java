package ar.edu.utn.frba.ddsi.autenticacion.api;

import ar.edu.utn.frba.ddsi.autenticacion.dto.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.autenticacion.dto.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.repositories.UsuariosRepository;
import ar.edu.utn.frba.ddsi.commons.auth.dto.UserAuthDTO;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// el abm de usuarios paso de donaciones a auth: estos tests vienen de donaciones y ahora corren
// contra /usuarios de auth. La contraseña ya no sale en las respuestas y se guarda con bcrypt
@SpringBootTest
class UsuarioServiceApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private ObjectMapper mapper;

    private MockMvc mockMvc;

    private Usuario usuario1;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        comoAdministrador();

        usuariosRepository.deleteAll();
        usuario1 = usuariosRepository.save(usuario("user1@test.com"));
        usuariosRepository.save(usuario("user2@test.com"));
    }

    @AfterEach
    void cerrarSesion() {
        SecurityContextHolder.clearContext();
    }

    // los controllers tienen @PreAuthorize: corren como un administrador logueado, con el mismo
    // principal que arma JwtAuthFilter a partir del token
    private void comoAdministrador() {
        var auth = new UsernamePasswordAuthenticationToken(
                new UserAuthDTO(1L, "admin_test"), null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR")));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private Usuario usuario(String username) {
        return Usuario.builder()
                .username(username)
                .contrasena(encoder.encode("password123"))
                .rol(Rol.DONANTE)
                .permisos(new ArrayList<>())
                .build();
    }

    @Test
    void FindUsuarioById() throws Exception {
        MvcResult result = mockMvc.perform(MockMvcRequestBuilders.get("/usuarios/{id}", usuario1.getId()))
                .andExpect(status().isOk())
                .andReturn();

        UsuarioResponse response = mapper.readValue(result.getResponse().getContentAsString(), UsuarioResponse.class);

        assertEquals(usuario1.getId(), response.id());
        assertEquals("user1@test.com", response.username());
        assertEquals(Rol.DONANTE, response.rol());
    }

    @Test
    void CreateUsuario() throws Exception {
        UsuarioRequest request = new UsuarioRequest("nuevo@test.com", "password123", Rol.DONANTE, List.of());

        MvcResult result = mockMvc.perform(MockMvcRequestBuilders.post("/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        UsuarioResponse response = mapper.readValue(result.getResponse().getContentAsString(), UsuarioResponse.class);

        assertEquals("nuevo@test.com", response.username());
        assertEquals(Rol.DONANTE, response.rol());

        Usuario guardado = usuariosRepository.findById(response.id()).orElseThrow();

        assertEquals("nuevo@test.com", guardado.getUsername());
        assertTrue(encoder.matches("password123", guardado.getContrasena()));
    }

    // antes lo probaba donaciones al dar de alta una entidad: el username repetido ahora lo rechaza auth
    @Test
    void CreateUsuarioDuplicado() throws Exception {
        UsuarioRequest request = new UsuarioRequest("user1@test.com", "password123", Rol.BENEFICIARIO, List.of());

        mockMvc.perform(MockMvcRequestBuilders.post("/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        assertEquals(2, usuariosRepository.count());
    }

    @Test
    void UpdateUser() throws Exception {
        UsuarioRequest request = new UsuarioRequest("actualizado@test.com", "passwordActualizada", Rol.DONANTE, List.of());

        MvcResult result = mockMvc.perform(MockMvcRequestBuilders.put("/usuarios/{id}", usuario1.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        UsuarioResponse response = mapper.readValue(result.getResponse().getContentAsString(), UsuarioResponse.class);

        assertEquals(usuario1.getId(), response.id());
        assertEquals("actualizado@test.com", response.username());

        Usuario actualizado = usuariosRepository.findById(usuario1.getId()).orElseThrow();

        assertEquals("actualizado@test.com", actualizado.getUsername());
        assertTrue(encoder.matches("passwordActualizada", actualizado.getContrasena()));
    }

    @Test
    void FindByUserIdFalla() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/usuarios/{id}", 99999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void UpdateByUserIdFalla() throws Exception {
        UsuarioRequest request = new UsuarioRequest("nuevo@test.com", "password123", Rol.DONANTE, List.of());

        mockMvc.perform(MockMvcRequestBuilders.put("/usuarios/{id}", 99999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }
}
