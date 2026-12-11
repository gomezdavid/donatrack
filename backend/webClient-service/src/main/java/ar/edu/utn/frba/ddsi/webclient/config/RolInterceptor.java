package ar.edu.utn.frba.ddsi.webclient.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

// mismo criterio que AdminRoleInterceptor pero para las secciones del donante y de
// la entidad: sin sesion va al login, y con otro rol rebota con 403. antes una entidad
// logueada podia entrar al panel del donante y /beneficiario tiraba 500 sin sesion
public class RolInterceptor implements HandlerInterceptor {
    private final String rol;

    public RolInterceptor(String rol) {
        this.rol = rol;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) throws Exception {
        var session = request.getSession(false);
        if (session == null || session.getAttribute("rol") == null) {
            response.sendRedirect("/acceso/login");
            return false;
        }
        if (!rol.equals(String.valueOf(session.getAttribute("rol")))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        return true;
    }
}
