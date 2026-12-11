package ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion;

import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "historial_subDonacion")
public class HistorialEstadoDonacion extends Autoincremental {

    @ManyToOne
    @JoinColumn(name = "subDonacion_id", referencedColumnName = "id")
    private SubDonacion subDonacion;

    @Column(name = "usuario_id")
    private Long responsable;

    @Column(name = "timestamp")
    private LocalDateTime timeStamp;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private EstadoDonacion estado;

    @Enumerated(EnumType.STRING)
    @Column(name = "estadoAnterior")
    private EstadoDonacion estadoAnterior;

    @Column(name = "razon")
    private String razon;

    @Column(name = "media_id", length = 36)
    private String mediaId;
}
