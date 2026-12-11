package ar.edu.utn.frba.ddsi.logistica.models.entities.camion;

import ar.edu.utn.frba.ddsi.logistica.models.PersistenteActivable;
import dev.morphia.annotations.Entity;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@Entity("camiones")
@NoArgsConstructor
public class Camion extends PersistenteActivable {
    private Long usuarioId;
    private String patente;
    private Double capacidadDeVolumen;
    private Double altura;
    private Double capacidadDeCarga;
    private EstadoCamion estado;
}
