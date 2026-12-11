package ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad;

import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "pedido")
public class Pedido extends Autoincremental {
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "necesidad_id", referencedColumnName = "id")
    private Necesidad necesidad;

    @ManyToOne
    @JoinColumn(name = "subCategoria_id", referencedColumnName = "id")
    private SubCategoria subCategoria;

    @Column(name = "cantidadObjetivo")
    private Double cantidadObjetivo;

    @Column(name = "cantidadActual")
    private Double cantidadActual;

    @OneToMany(mappedBy = "pedido")
    private List<SubDonacion> subDonaciones;

    public Pedido(SubCategoria subCategoria, Double cantidadObjetivo, Double cantidadActual) {
        this.subCategoria = subCategoria;
        this.cantidadObjetivo = cantidadObjetivo;
        this.cantidadActual = cantidadActual;
        this.subDonaciones = new ArrayList<>();
    }

    public Boolean seCumpleObjetivo(){
        double epsilon = 0.0001d;
        return cantidadObjetivo - cantidadActual < epsilon;
    }

    public void asignarSubDonacion(SubDonacion subDonacion){
        if(!Objects.equals(subDonacion.getSubCategoria().getId(), subCategoria.getId()))
            throw new BusinessException("Se quiere asignar una subdonacion de una subcategoria incorrecta");
        if(subDonacion.getEstado() != EstadoDonacion.Deposito)
            throw new BusinessException("Se quiere asignar una subdonacion que no se encuentra en deposito");

        cantidadActual += subDonacion.getCantidad();
        subDonacion.setPedido(this);
    }

    public void eliminarSubDonacion(SubDonacion subDonacion){
        if(subDonacion.getPedido() != this)
            throw new BusinessException("Se quiere eliminar una subdonacion que no se encuentra en el pedido");

        cantidadActual -= subDonacion.getCantidad();
        subDonacion.setPedido(null);
    }

    public Pedido duplicar(){
        return Pedido.builder()
                .necesidad(necesidad).subCategoria(subCategoria)
                .cantidadObjetivo(cantidadObjetivo).cantidadActual(0.0)
                .subDonaciones(new ArrayList<>()).build();
    }
}
