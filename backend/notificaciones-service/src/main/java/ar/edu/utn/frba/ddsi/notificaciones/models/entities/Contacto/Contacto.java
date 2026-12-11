package ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto;

import ar.edu.utn.frba.ddsi.notificaciones.models.Autoincremental;
import ar.edu.utn.frba.ddsi.notificaciones.models.Persistente;
import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name="contacto")
public class Contacto extends Autoincremental {

    @Enumerated(EnumType.STRING)
    @Column(name = "medio_notificacion")
    private MedioNotificacion medioNotificacion;

    @Column(name = "identificador")
    private String identificador;

    public static Boolean esValido(Contacto contacto) {
        if (contacto.medioNotificacion == null || contacto.identificador == null) return false;
        return switch (contacto.medioNotificacion) {
            case EMAIL -> contacto.identificador
                    .matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z0-9.-]+$");
            case SMS, WHATSAPP -> contacto.identificador
                    .matches("^\\+[0-9]{8,15}$");
            default -> false;
        };
    }

    public boolean mismoMedio(Contacto contacto) {
        return medioNotificacion.equals(contacto.medioNotificacion);
    }

    public boolean mismoMedio(MedioNotificacion medio) {
        return medioNotificacion.equals(medio);
    }
}
