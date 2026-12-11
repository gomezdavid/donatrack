package ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion;

import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;


import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.*;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "subDonacion")
public class SubDonacion extends Autoincremental {
    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private EstadoDonacion estado;

    @ManyToOne
    @JoinColumn(name = "donacion_id", referencedColumnName = "id")
    private Donacion donacion;

    @ManyToOne
    @JoinColumn(name = "subCategoria_id", referencedColumnName = "id")
    private SubCategoria subCategoria;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "pedido_id", referencedColumnName = "id")
    private Pedido pedido;

    @Column(name = "cantidad")
    private Double cantidad;

    @Column(name = "pesoKg")
    private Double pesoKg;

    @Column(name = "volumenM3")
    private Double volumenM3;

    @OneToMany(mappedBy = "subDonacion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Bien> bienes;

    @OneToMany(mappedBy = "subDonacion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<HistorialEstadoDonacion> historial;

    public Boolean estaDisponible(){
        return estado == EstadoDonacion.Deposito;
    }

    // estado inicial: toda subdonacion arranca en el deposito
    public HistorialEstadoDonacion ingresarAlDeposito(Long responsableId, String razon, LocalDateTime cuando) {
        if (estado != null)
            throw new BusinessException("la subdonación ya ingresó al depósito");
        return registrarEstado(EstadoDonacion.Deposito, responsableId, razon, null, cuando);
    }

    // valida contra el diagrama de estados y recien ahi deja el registro en el historial:
    // un cambio rechazado no queda auditado como si hubiera pasado
    public HistorialEstadoDonacion cambiarEstado(EstadoDonacion nuevo, Long responsableId, String razon, String mediaId, LocalDateTime cuando) {
        if (nuevo == null)
            throw new BusinessException("el estado nuevo es obligatorio");
        if (estado == null)
            throw new BusinessException("la subdonación todavía no ingresó al depósito");
        if (!estado.puedePasarA(nuevo))
            throw new BusinessException(motivoRechazo(nuevo));
        // asignada sin pedido no tendria a quien entregarse
        if (nuevo == EstadoDonacion.Asignado && pedido == null)
            throw new BusinessException("para asignar la subdonación primero hay que sumarla a un pedido");
        return registrarEstado(nuevo, responsableId, razon, mediaId, cuando);
    }

    public HistorialEstadoDonacion cambiarEstado(Usuario responsable, EstadoDonacion nuevo, String razon, String imagen, LocalDateTime time) {
        return cambiarEstado(nuevo, responsable != null ? responsable.getId() : null, razon, imagen, time);
    }

    public boolean estaEn(EstadoDonacion otro) {
        return estado == otro;
    }

    private HistorialEstadoDonacion registrarEstado(EstadoDonacion nuevo, Long responsableId, String razon, String mediaId, LocalDateTime cuando) {
        HistorialEstadoDonacion registro = HistorialEstadoDonacion.builder()
                .subDonacion(this)
                .responsable(responsableId)
                .estado(nuevo)
                .estadoAnterior(this.estado)
                .razon(razon)
                .mediaId(mediaId)
                .timeStamp(cuando)
                .build();
        if (historial == null) historial = new ArrayList<>();
        historial.add(registro);
        estado = nuevo;
        return registro;
    }

    private String motivoRechazo(EstadoDonacion nuevo) {
        if (estado.esFinal())
            return "la subdonación está en " + estado + ", que es un estado final: no puede pasar a " + nuevo;
        return "la subdonación no puede pasar de " + estado + " a " + nuevo
                + " (desde " + estado + " solo puede pasar a " + estado.siguientes() + ")";
    }

    public Double getCantidad() {
        if (cantidad != null) {
            return cantidad;
        }
        if (bienes != null && !bienes.isEmpty()) {
            return bienes.stream()
                    .map(Bien::getCantidad)
                    .filter(Objects::nonNull)
                    .mapToDouble(Double::doubleValue)
                    .sum();
        }
        return 0.0;
    }

    public Double getPesoKg() {
        if (pesoKg != null) {
            return pesoKg;
        }
        if (bienes != null && !bienes.isEmpty()) {
            return bienes.stream()
                    .map(Bien::getPesoKg)
                    .filter(Objects::nonNull)
                    .mapToDouble(Double::doubleValue)
                    .sum();
        }
        return 0.0;
    }

    public Double getVolumenM3() {
        if (volumenM3 != null) {
            return volumenM3;
        }
        if (bienes != null && !bienes.isEmpty()) {
            return bienes.stream()
                    .map(Bien::getVolumenM3)
                    .filter(Objects::nonNull)
                    .mapToDouble(Double::doubleValue)
                    .sum();
        }
        return 0.0;
    }

    // "15 unidades de camperas de abrigo" (antes salia "15.0 UNIDADES de ...")
    public String cantidadYNombre() {
        double c = getCantidad();
        String numero = c == Math.rint(c) ? String.valueOf((long) c) : String.valueOf(c);
        return numero + " " + String.valueOf(subCategoria.getUnidadMinima()).toLowerCase() + " de " + subCategoria.getDescripcion();
    }

    public void eliminarConteoBien(Bien bien) {
        cantidad  -= bien.getCantidad();
        volumenM3 -= bien.getVolumenM3();
        pesoKg    -= bien.getPesoKg();
    }
    public void agregarConteoBien(Bien bien) {
        cantidad  += bien.getCantidad();
        volumenM3 += bien.getVolumenM3();
        pesoKg    += bien.getPesoKg();
    }

}
