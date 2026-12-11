package ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion;

import ar.edu.utn.frba.ddsi.notificaciones.models.Autoincremental;
import ar.edu.utn.frba.ddsi.notificaciones.models.Persistente;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.Destinatario;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "notificacion")
public class Notificacion extends Autoincremental {
    @Column(name = "mensaje")
    private String mensaje;

    @ManyToOne
    @JoinColumn(name = "destinatario_id")
    private Destinatario destinatario;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_notificacion")
    private EstadoNotificacion estadoNotificacion;

    // sin cascade hibernate no guardaba el historial y toda notificacion terminaba en 500
    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "notificacion_id", referencedColumnName = "id")
    private List<HistorialNotificacion> historialEstados;

    @Column(name = "fecha")
    private LocalDateTime fecha;

    // solo se usa al enviar el mail, no se guarda
    @Transient
    private String asunto;

    public Notificacion(String mensaje, Destinatario destinatario) {
        this.mensaje = mensaje;
        this.destinatario = destinatario;
        this.estadoNotificacion = EstadoNotificacion.PENDIENTE;
        this.historialEstados = new ArrayList<>();
        this.fecha = LocalDateTime.now();
    }

    public void actualizarEstado(EstadoNotificacion nuevoEstado, String razon) {
        this.estadoNotificacion = nuevoEstado;
        if (historialEstados == null) historialEstados = new ArrayList<>();
        historialEstados.add(new HistorialNotificacion(LocalDateTime.now(), nuevoEstado, razon));
    }
}
