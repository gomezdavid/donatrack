package ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion;

import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "bien")
public class Bien extends Autoincremental {
    @Column(name = "descripcion")
    private String descripcion;

    @Column(name = "media_id", length = 36)
    private String mediaId;

    @Column(name = "cantidad")
    private Double cantidad;

    @Column(name = "pesoKg")
    private Double pesoKg;

    @Column(name = "volumenM3")
    private Double volumenM3;

    @ManyToOne
    @JoinColumn(name = "subDonacion_id", referencedColumnName = "id")
    private SubDonacion subDonacion;

    @Column(name = "vencimiento")
    private LocalDate vencimiento;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private EstadoUso estado;

    public Boolean estaEnBuenEstado(){
        return estado == EstadoUso.NUEVO;
    }

    public Boolean estaFresco(){
        return vencimiento != null && vencimiento.isAfter(LocalDate.now());
    }

    public static void validarBien(Bien bien, Categoria cat) {
        if (bien.cantidad == null || bien.cantidad <= 0)
            throw new BusinessException("la cantidad del bien " + bien.descripcion + " debe ser mayor a cero");
        if (bien.cantidad % 1 != 0)
            throw new BusinessException("la cantidad del bien " + bien.descripcion + " debe ser un número entero");
        if (bien.pesoKg == null || bien.pesoKg <= 0)
            throw new BusinessException("el peso del bien " + bien.descripcion + " debe ser mayor a cero");
        if (bien.volumenM3 == null || bien.volumenM3 <= 0)
            throw new BusinessException("el volumen del bien " + bien.descripcion + " debe ser mayor a cero");

        if(cat.requiereEstado()){
            if(bien.estado == null)
                throw new BusinessException("el bien "+ bien.descripcion +" requiere tener especificado su estado");
            if(bien.vencimiento != null)
                throw new BusinessException("el bien "+ bien.descripcion +" no debe tener fecha de vencimiento");
        }

        if(cat.requiereVencimiento()){
            if(bien.vencimiento == null)
                throw new BusinessException("el bien "+ bien.descripcion +" requiere tener especificado su fecha de vencimiento");
            if(bien.vencimiento.isBefore(LocalDate.now()))
                throw new BusinessException("la fecha de vencimiento del bien " + bien.descripcion + " no puede ser anterior a hoy");
            if(bien.estado != null)
                throw new BusinessException("el bien "+ bien.descripcion +" no debe tener estado");
        }
    }

    public static Boolean sePuedenCombinar(Bien b1, Bien b2, Categoria cat){
        if(cat.requiereEstado())
            return b1.estado == b2.estado;

        if (cat.requiereVencimiento())
            return b1.vencimiento.isEqual(b2.vencimiento);
        return true;
    }
}
