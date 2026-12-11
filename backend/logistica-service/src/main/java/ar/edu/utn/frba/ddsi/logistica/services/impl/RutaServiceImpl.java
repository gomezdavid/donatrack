package ar.edu.utn.frba.ddsi.logistica.services.impl;

import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.*;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.ConfirmarEntregaRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaResponse;
import ar.edu.utn.frba.ddsi.logistica.events.LogisticaEventPublisher;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.logistica.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.UbicacionCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mapper.MapperRuta;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.*;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.*;
import ar.edu.utn.frba.ddsi.logistica.services.RutaService;
import ar.edu.utn.frba.ddsi.logistica.services.clients.DonacionesClient;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RequiredArgsConstructor
@Service
public class RutaServiceImpl implements RutaService {
    private static final String ENTREGA_SIN_CONFIRMAR = "la ruta terminó sin que se confirmara la entrega";

    private final RutaRepository rutaRepository;
    private final CamionRepository camionRepository;
    private final EntregaRepository entregaRepository;
    private final PlanificacionRepository planificacionRepository;
    private final LogisticaEventPublisher eventPublisher;
    private final UbicacionRepository ubicacionRepository;

    private final DonacionesClient donacionesClient;

    @Value("${app.webhook.warehouse.latitud}")
    private Double warehouseLat;
    @Value("${app.webhook.warehouse.longitud}")
    private Double warehouseLong;


    @Override
    public Pagina<RutaResponse> findAll(Pageable pageable) {
        return Pagina.toDTO(rutaRepository.findAllByActivoTrue(pageable), MapperRuta::toResponse);
    }

    @Override
    public RutaResponse findById(Long id) {
        return MapperRuta.toResponse(getRuta(id));
    }

    @Override
    public void iniciarRecorrido(Long id) {
        Ruta ruta = getRuta(id);

        if (ruta.getEstado() != EstadoRuta.PLANIFICA)
            throw new BusinessException("Solo se puede iniciar el recorrido de una ruta planificada");

        ruta.iniciarRecorrido();
        ruta.getDestinos().forEach(d -> entregaRepository.save(d.getEntrega()));

        camionRepository.save(ruta.getCamion());
        generarUbicacion(ruta.getCamion());
        rutaRepository.save(ruta);

        donacionesClient.inicioTranslado(ruta);
        eventPublisher.publicarInicioRuta(ruta);
    }

    @Override
    public void finalizarRecorrido(Long id) {
        Ruta ruta = getRuta(id);

        if (ruta.getEstado() != EstadoRuta.EN_CURSO)
            throw new BusinessException("Solo se puede finalizar el recorrido de una ruta en proceso");

        ruta.completar();
        camionRepository.save(ruta.getCamion());
        rutaRepository.save(ruta); // Si entrega no se guarda como referencia cambiar
        List<Entrega> noRecibidas = ruta.getEntregas().stream().filter(Entrega::noEntregada).toList();

        // las que siguen en traslado nadie las confirmo: en donaciones no pueden volver directo a
        // asignadas, primero quedan como entrega fallida y se avisa como entrega no satisfactoria
        noRecibidas.stream()
                .filter(e -> EstadoEntrega.EN_TRASLADO.equals(e.getEstado()))
                .forEach(e -> {
                    e.setEstado(EstadoEntrega.NO_RECIBIDA);
                    donacionesClient.actualziacionEntrega(ruta.getCamion(), e, ENTREGA_SIN_CONFIRMAR);
                    eventPublisher.publicarEntregaNoSatisfactoria(e, ENTREGA_SIN_CONFIRMAR, true);
                });

        noRecibidas.forEach(e -> e.setEstado(EstadoEntrega.PENDIENTE));
        donacionesClient.avisarDeposito(noRecibidas, ruta.getCamion());
        noRecibidas.forEach(entregaRepository::save);
    }

    @Override
    public void procesarRutas(WebhookPayload payload) {
        PlanificacionRuta planificacion = getPlanificacion(payload.requestId());

        if (!EstadoPlanificacion.PENDIENTE.equals(planificacion.getEstado()))
            return;

        if ("routing.completed".equals(payload.eventType()))
            generarRutas(payload.data(), planificacion);
        else if ("routing.failed".equals(payload.eventType()))
            cancelarPlanificacionRuta(payload.error(), planificacion);
    }


    @Override
    public void crearRuta(RouteResultDTO routeResult) {
        Camion camion = getCamion(routeResult.truckId());

        List<Destino> destinos = routeResult
                .stops()
                .stream()
                .map(s -> crearDestino(s, camion))
                .toList();

        Ruta ruta = MapperRuta.toEntity(routeResult, camion, destinos);
        rutaRepository.save(ruta);

        // las donaciones de la ruta quedan "Lista para entregar" (no falla si donaciones esta caida)
        donacionesClient.listoParaEntrega(ruta);
    }


    private Destino crearDestino(StopDTO stop, Camion camion) {
        Entrega entrega = getEntrega(stop.deliveryCode());
        entrega.asignarCamion(camion);
        entregaRepository.save(entrega);

        return new Destino(
                stop.stopNumber(),
                LocalDateTime.parse(stop.estimatedArrivalTime(), DateTimeFormatter.ISO_DATE_TIME),
                entrega
        );
    }

    private void procesarNoAsignadas(List<UnassignedDeliveryDTO> noAsignadas) {
        noAsignadas.forEach(n -> {
            Entrega entrega = entregaRepository.findByDeliveryCodeAndActivoTrue(n.deliveryCode()).orElseThrow(() -> new ResourceNotFoundException("La entrega no existe"));
            entrega.devolverADeposito();
            entregaRepository.save(entrega);
        });
    }

    private Ruta getRuta(Long id) {
        return rutaRepository.findByIdAndActivoTrue(id).orElseThrow(() -> new ResourceNotFoundException("Ruta no encontrada"));
    }

    private Camion getCamion(String id) {
        return camionRepository.findByPatenteAndActivoTrue(id).orElseThrow(() -> new ResourceNotFoundException("El camion buscado no existe"));
    }

    private PlanificacionRuta getPlanificacion(String id){
        return planificacionRepository.findByRequestIdAndActivoTrue(id).orElseThrow(() -> new ResourceNotFoundException("La planificacion no existe"));
    }

    private Entrega getEntrega(String id){
        return entregaRepository.findByDeliveryCodeAndActivoTrue(id).orElseThrow(()->new ResourceNotFoundException("no se encontraba la entrega solicitada"));
    }

    private void generarRutas(RoutingData data, PlanificacionRuta planificacion){
        data.routes().forEach(this::crearRuta);
        procesarNoAsignadas(data.unassignedDeliveries());

        planificacion.completarPlanifiacion(
                data.unassignedDeliveries().stream()
                .map(UnassignedDeliveryDTO::deliveryCode)
                .toList()
        );
        planificacionRepository.save(planificacion);
    }

    private void cancelarPlanificacionRuta(RoutingError error, PlanificacionRuta planificacion){
        String codigoError = error != null ? error.code() : "UNKNOWN_ERROR";
        String mensajeError = error != null ? error.message() : "Error desconocido en el motor de ruteo";
        System.out.println("[" + codigoError + "] " + "error al planificar ruta: " + mensajeError);

        planificacion.setEstado(EstadoPlanificacion.FALLIDA);
        planificacionRepository.save(planificacion);
        this.setEntregasPendiente(planificacion.getDeliveryCodes());
    }

    private void setEntregasPendiente(List<String> codes){
        // no have falta paginado porque tiene como maximo 100
        entregaRepository.findAllInRuta(codes).forEach(e -> {
                    e.setEstado(EstadoEntrega.PENDIENTE);
                    entregaRepository.save(e);
                }
        );
    }

    private void generarUbicacion(Camion camion) {
        UbicacionCamion ubicacion = UbicacionCamion
                .builder()
                .camion(camion)
                .latitud(warehouseLat)
                .longitud(warehouseLong)
                .velocidad(0.0)
                .timestamp(LocalDateTime.now())
                .build();

        ubicacionRepository.save(ubicacion);
    }
}
