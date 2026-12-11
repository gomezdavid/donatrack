package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin;

// columna elegible en la pantalla de consultas. En el form viaja solo la clave; la ruta es el
// campo graphql que la trae (con puntos para lo anidado, ej. "camion.patente")
public record ColumnaConsultaDTO(
        String clave,
        String titulo,
        String ruta,
        Tipo tipo
) {
    public enum Tipo { TEXTO, NUMERO, FECHA, FECHA_HORA, ESTADO }
}
