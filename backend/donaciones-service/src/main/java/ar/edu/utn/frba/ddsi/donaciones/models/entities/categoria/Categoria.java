package ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria;

import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "categoria")
public class Categoria extends Autoincremental {
    @Column(name = "descripcion")
    private String descripcion;
    @Enumerated(EnumType.STRING)
    @Column(name = "atributo")
    private Atributo atributo;

    @OneToMany(mappedBy = "categoria")
    private List<SubCategoria> subCategorias;

    public Boolean requiereVencimiento(){
        return atributo == Atributo.VENCIMIENTO;
    }

    public Boolean requiereEstado(){
        return atributo == Atributo.USO;
    }
}
