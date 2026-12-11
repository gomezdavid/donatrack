package ar.edu.utn.frba.ddsi.donaciones.models.entities.donante;

import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.Asignado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "donante")
public class Donante extends Asignado {
    // HUMANO
    @Column(name = "nombre")
    private String    nombre;

    @Column(name = "apellido")
    private String    apellido;

    @Column(name = "fechaNacimiento")
    private LocalDate fechaNacimiento;

    @Column(name = "genero")
    private String    genero;

    // JURIDICO
    @Column(name = "razonSocial")
    private String           razonSocial;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipoOrganizacion")
    private TipoOrganizacion tipoOrganizacion;

    @Enumerated(EnumType.STRING)
    @Column(name = "rubro")
    private Rubro            rubro;

    // REPRESENTACION
    @ManyToOne
    @JoinColumn(name = "representante_de_id")
    private Donante representado;

    @OneToMany(mappedBy = "representado")
    private List<Donante>    representantes;

    // COMPARTIDO
    @Enumerated(EnumType.STRING)
    @Column(name = "tipoDonante")
    private TipoDonante tipoDonante;

    @Column(name = "ultimaDonacionRealizada")
    private LocalDate   ultimaDonacionRealizada;

    @Embedded
    private Direccion   direccion;

    @Column(name = "documento")
    private String      documento;

    @Transient
    private Usuario usuario = null;

    @Column(name = "mail")
    private String      mail;

    public Integer getEdad(){
        if(fechaNacimiento != null)
            return LocalDate.now().getYear() -  fechaNacimiento.getYear();
        return null;
    }

    public void agregarRepresentante(Donante representante){
        if(tipoDonante != TipoDonante.JURIDICO)
            throw new BusinessException("Solo una persona juridica puede tener representantes");
        if(representante.tipoDonante != TipoDonante.HUMANO)
            throw new BusinessException("Solo una persona humana puede ser un representanteId");
        
        representante.setRepresentado(this);
        if(representantes == null) {
            representantes = new ArrayList<>();
        }
        if(!representantes.contains(representante)) {
            representantes.add(representante);
        }
    }

    public void quitarRepresentante(Donante representante){
        if(tipoDonante != TipoDonante.JURIDICO)
            throw new BusinessException("Solo una persona jurídica puede tener representantes");
        if(representante.representado == null || !Objects.equals(representante.representado.getId(), getId()))
            throw new BusinessException("El representante no pertenece a este donante");

        representante.setRepresentado(null);
        if(representantes != null) {
            representantes.remove(representante);
        }
    }

    public void validarRepresentante(Donante representante){
        if(tipoDonante == TipoDonante.HUMANO)
            if(representante != null)
                throw new BusinessException("una persona humana no puede tener un representante");
            else
                return;

        if(representante == null)
            throw new BusinessException("una organización no puede donar sin un representante");
        
        if(representante.tipoDonante == TipoDonante.JURIDICO)
            throw new BusinessException("una organización no puede ser un representante");

        representantes
                .stream()
                .filter(r -> Objects.equals(r.getId(), representante.getId()))
                .findFirst()
                .orElseThrow(()-> new BusinessException("La organización no reconoce al representante"));
    }
}