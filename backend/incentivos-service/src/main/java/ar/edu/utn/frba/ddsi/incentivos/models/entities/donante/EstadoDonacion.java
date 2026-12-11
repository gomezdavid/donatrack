package ar.edu.utn.frba.ddsi.incentivos.models.entities.donante;

// copia local del estado para no acoplar el servicio con donaciones-service
public enum EstadoDonacion {
    Deposito,
    Asignado,
    ListoEntrega,
    EnTraslado,
    Entregado,
    EntregaFallida,
    Vencido
}
