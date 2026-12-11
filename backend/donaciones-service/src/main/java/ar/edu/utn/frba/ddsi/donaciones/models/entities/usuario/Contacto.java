package ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;


@AllArgsConstructor
@Getter
@Setter
public class Contacto {
    private TipoContacto tipo;
    private String       identificador;

    public static Boolean esValido(TipoContacto tipo, String identificador){
        return switch (tipo){
            case EMAIL -> identificador
                    .matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z0-9.-]+$");
            case SMS, WHATSAPP -> identificador
                    .matches("^\\+[0-9]+$");
            default -> false;
        };
    }
}
