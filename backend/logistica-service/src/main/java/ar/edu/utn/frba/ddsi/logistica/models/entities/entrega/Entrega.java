package ar.edu.utn.frba.ddsi.logistica.models.entities.entrega;

import ar.edu.utn.frba.ddsi.logistica.models.PersistenteActivable;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Reference;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter @Setter
@SuperBuilder
@NoArgsConstructor
@Entity("entregas")
public class Entrega extends PersistenteActivable {
    private Long donanteId;
    private Long beneficiarioId;

    private String deliveryCode;

    private String direccion;
    private Double latitud;
    private Double longitud;

    private Double pesoKg;
    private Double volumenM3;
    private Double cantidad;

    private EstadoEntrega estado;
    @Reference
    private Camion camionResponsable;
    private String imagen;
    // lo que escribio la entidad al avisar que no le llego, para que lo revise un administrador
    private String motivoNoRecibida;

    // la entidad informa que no recibio la entrega en el dia: queda "No recibida" hasta que
    // termina la ruta y vuelve al deposito (pendiente) para replanificarla
    public void informarNoRecibida(String motivo) {
        estado = EstadoEntrega.NO_RECIBIDA;
        motivoNoRecibida = motivo;
    }

    public void devolverADeposito() {
        estado = EstadoEntrega.PENDIENTE;
        camionResponsable = null;
    }

    public void asignarCamion(Camion camion){
        estado = EstadoEntrega.ASIGNADA;
        camionResponsable = camion;
    }

    public boolean noEntregada() {
        return !EstadoEntrega.ENTREGADA.equals(estado);
    }
}
