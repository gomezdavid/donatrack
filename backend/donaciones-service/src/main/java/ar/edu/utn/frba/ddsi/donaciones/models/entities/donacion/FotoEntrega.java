package ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion;

import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.*;

// cada foto que sube la entidad al confirmar la recepcion (puede subir varias). el archivo
// vive en el media-service, aca queda el id y a que cambio de estado pertenece
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "foto_entrega")
public class FotoEntrega extends Autoincremental {

    @ManyToOne(optional = false)
    @JoinColumn(name = "historial_id", referencedColumnName = "id")
    private HistorialEstadoDonacion historial;

    @Column(name = "media_id", length = 36, nullable = false)
    private String mediaId;
}
