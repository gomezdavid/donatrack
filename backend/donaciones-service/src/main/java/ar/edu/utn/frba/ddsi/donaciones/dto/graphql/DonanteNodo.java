package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;

// solo lo que se puede mostrar de un donante (sin documento, mail ni direccion)
public record DonanteNodo(
        Long id,
        TipoDonante tipo,
        String nombre
) {
    // lo usa el select new de la consulta: arma el nombre igual que DonacionMapper.donanteNombre
    public DonanteNodo(Long id, TipoDonante tipo, String nombre, String apellido, String razonSocial) {
        this(id, tipo, nombreVisible(tipo, nombre, apellido, razonSocial));
    }

    private static String nombreVisible(TipoDonante tipo, String nombre, String apellido, String razonSocial) {
        if (tipo == TipoDonante.JURIDICO) return razonSocial;
        String completo = ((nombre != null ? nombre : "") + " " + (apellido != null ? apellido : "")).trim();
        return completo.isEmpty() ? null : completo;
    }
}
