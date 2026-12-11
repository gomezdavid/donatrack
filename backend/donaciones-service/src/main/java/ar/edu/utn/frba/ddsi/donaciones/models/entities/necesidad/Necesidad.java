package ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad;

import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "necesidad")
public class Necesidad extends Autoincremental {
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "beneficiario_id", referencedColumnName = "id")
    private Beneficiario beneficiario;

    @Column(name = "descripcion")
    private String descripcion;

    @OneToMany(mappedBy = "necesidad")
    private List<Pedido> pedidos;

    @Column(name = "fechaInicio")
    private LocalDate fechaInicio;
    @Column(name = "fechaFin")
    private LocalDate fechaFinalizacion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private EstadoNecesidad estado;

    public Boolean seCumpleObjetivo(){
        return pedidos.stream().allMatch(Pedido::seCumpleObjetivo);
    }

    public Optional<Pedido> getPedido(SubDonacion subDonacion) {
        return pedidos.stream().filter(p->
                Objects.equals(
                subDonacion.getSubCategoria().getId(),
                        p.getSubCategoria().getId()
        )).findFirst();
    }

    public Optional<Pedido> getPedido(Long subCategoriaId){
        return pedidos.stream()
                .filter(p ->
                        p.getSubCategoria().getId()
                                .equals(subCategoriaId))
                .findFirst();
    }
    public boolean contieneSubCategoria(Long subCategoriaId) {
        return pedidos
                .stream()
                .anyMatch(p -> Objects.equals(
                        p.getSubCategoria().getId(),
                        subCategoriaId
                ));
    }

    public LocalDate getProximaFecha() {
        if(fechaFinalizacion == null)
            return null;

        // misma cantidad de dias que el periodo original (antes los argumentos estaban
        // invertidos y la renovacion nacia con una fecha en el pasado)
        return LocalDate.now().plusDays(ChronoUnit.DAYS.between(fechaInicio, fechaFinalizacion));
    }

    public Necesidad duplicar() {
        return Necesidad.builder()
                .beneficiario(beneficiario)
                .descripcion(descripcion)
                .pedidos(pedidos.stream().map(Pedido::duplicar).toList())
                .fechaInicio(LocalDate.now())
                .fechaFinalizacion(getProximaFecha())
                .estado(EstadoNecesidad.enProceso)
                .build();
    }

    public boolean esRecurrente() {
        return fechaFinalizacion != null;
    }

    public Optional<Necesidad> finalizar() {
        if(estado != EstadoNecesidad.enProceso)
            throw new BusinessException("se esta queriendo finalizar una necesidad que no esta en proceso");

        estado = EstadoNecesidad.finalizada;
        if(fechaFinalizacion != null)
            return Optional.of(duplicar());
        return Optional.empty();
    }
}
