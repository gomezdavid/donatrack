package ar.edu.utn.frba.ddsi.incentivos.models.entities.donante;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.Asignado;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Persistente;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.aspectj.weaver.patterns.AbstractSignaturePattern;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "sub_donacion")
public class SubDonacion extends Asignado {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donante_id")
    private Donante donante;


    @Column(name = "fecha")
    private LocalDateTime fecha;

    @Column(name = "cantidad")
    private Double cantidad;

    // nombre de la categoria/subcategoria, lo guardamos como string para no acoplar con donaciones-service
    @Column(name = "categoria")
    private String categoria;

    @Column(name = "subCategoria")
    private String subCategoria;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private EstadoDonacion estado;

    @Column(name = "beneficiario_asignado_id")
    private Long beneficiarioAsignadoId;
}
