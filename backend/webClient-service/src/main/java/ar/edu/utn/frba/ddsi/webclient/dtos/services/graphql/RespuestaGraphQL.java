package ar.edu.utn.frba.ddsi.webclient.dtos.services.graphql;

import java.util.List;
import java.util.Map;

// respuesta estandar de /graphql: lo que se pudo resolver viene en data y lo que fallo en errors
// (con el mismo http 200), por eso hay que mirar errors aunque la llamada no tire excepcion
public record RespuestaGraphQL(
        Map<String, Object> data,
        List<ErrorGraphQL> errors
) {
    public record ErrorGraphQL(
            String message,
            Map<String, Object> extensions
    ) {
        // FORBIDDEN, BAD_REQUEST, NOT_FOUND... (lo pone spring graphql en extensions.classification)
        public String clasificacion() {
            Object clasificacion = extensions != null ? extensions.get("classification") : null;
            return clasificacion != null ? clasificacion.toString() : "";
        }
    }
}
