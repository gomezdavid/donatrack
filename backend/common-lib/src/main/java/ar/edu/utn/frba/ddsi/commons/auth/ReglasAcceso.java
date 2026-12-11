package ar.edu.utn.frba.ddsi.commons.auth;

// reglas de @PreAuthorize que usan los controllers de todos los servicios, asi se
// leen igual en todos lados. JwtAuthFilter carga el rol como ROLE_<rol> y el id del
// usuario en principal.id. SERVICIO es el token que se piden los servicios entre si
// (y el cliente web para las paginas publicas y el registro, donde no hay nadie logueado)
public final class ReglasAcceso {
    private ReglasAcceso() {}

    public static final String AUTENTICADO = "isAuthenticated()";

    public static final String ADMIN = "hasRole('ADMINISTRADOR')";

    public static final String ADMIN_O_SERVICIO = "hasAnyRole('ADMINISTRADOR','SERVICIO')";

    public static final String ADMIN_O_ENTIDAD = "hasAnyRole('ADMINISTRADOR','BENEFICIARIO','SERVICIO')";

    // lo que hace el chofer desde la app de logistica
    public static final String CHOFER = "hasAnyRole('CONDUCTOR','ADMINISTRADOR','SERVICIO')";

    // el propio usuario sobre sus datos (el parametro del metodo se tiene que llamar id),
    // o el admin y los servicios. donante y entidad comparten id con su usuario
    public static final String PROPIO = "hasAnyRole('ADMINISTRADOR','SERVICIO') or #id == principal.id";
}
