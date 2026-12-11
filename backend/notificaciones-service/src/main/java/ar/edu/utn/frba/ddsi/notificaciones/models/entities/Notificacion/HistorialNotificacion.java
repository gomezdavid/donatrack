package ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion;

import ar.edu.utn.frba.ddsi.notificaciones.models.Autoincremental;
import ar.edu.utn.frba.ddsi.notificaciones.models.Persistente;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "historial_notificacion")
public class HistorialNotificacion extends Autoincremental {
    @Column(name = "timestamp")
    private LocalDateTime timeStamp;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private EstadoNotificacion estado;

    @Column(name = "descripcion")
    private String descripcion;
}
