package ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario;

import ar.edu.utn.frba.ddsi.donaciones.models.Asignado;
import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "beneficiario")
public class Beneficiario extends Asignado {
    @Enumerated(EnumType.STRING)
    @Column(name = "tipoEntidad")
    private TipoEntidad tipoEntidad;

    @Embedded
    private Direccion direccion;

    @Column(name = "razonSocial")
    private String razonSocial;

    @Column(name = "ultimaDonacionRealizada")
    private LocalDate ultimaDonacionRecibida;

    @Transient
    private Usuario usuario = null;

    @Column(name = "cantActual")
    private Long cantActual;

    @Column(name = "cantAnterior")
    private Long cantAnterior;

    @OneToMany(mappedBy = "beneficiario")
    private List<Necesidad> necesidades;


    public void registrarNuevaDonacion() {
        cantActual++;
        ultimaDonacionRecibida = LocalDate.now();
    }
}
