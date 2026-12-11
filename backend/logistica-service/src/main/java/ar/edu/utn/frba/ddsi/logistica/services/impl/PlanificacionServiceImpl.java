package ar.edu.utn.frba.ddsi.logistica.services.impl;

import ar.edu.utn.frba.ddsi.logistica.dto.ruta.PlanificacionRutaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.*;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.logistica.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.EstadoCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mapper.MapperCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mapper.MapperEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mapper.MapperPlanificacionRuta;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.PlanificacionRuta;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.PlanificacionRepository;
import ar.edu.utn.frba.ddsi.logistica.services.PlanificacionService;
import ar.edu.utn.frba.ddsi.logistica.services.clients.RouteGeneratorClient;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlanificacionServiceImpl implements PlanificacionService {
    private final EntregaRepository entregaRepository;
    private final CamionRepository camionRepository;
    private final RouteGeneratorClient routeGeneratorClient;
    private final PlanificacionRepository planificacionRepository;

    @Value("${app.warehouse.direccion:Mozart 2300, CABA (Sede Campus)}")
    private String warehouseDireccion;

    @Value("${app.warehouse.latitud:-34.6592}")
    private Double warehouseLatitud;

    @Value("${app.warehouse.longitud:-58.4678}")
    private Double warehouseLongitud;

    @Value("${app.webhook.callback-url}")
    private String callbackUrl;

    @Override
    public PlanificacionRutaResponse findById(Long id) {
        return MapperPlanificacionRuta.toResponse(getPlanificacion(id));
    }


    @Override
    public void solicitarPlanificacion() {
        Pageable camPage = PageRequest.of(0, 10);
        Pageable entPage = PageRequest.of(0, 100);
        Page<Camion> pagCam; Page<Entrega> pagEnt;
        do {
            pagCam = camionRepository.findAllByActivoTrueAndEstado(camPage, EstadoCamion.DISPONIBLE);
            pagEnt = entregaRepository.findAllByActivoTrueAndEstado(entPage, EstadoEntrega.PENDIENTE);
            solicitarBache(pagCam, pagEnt);
            camPage = camPage.next(); entPage = entPage.next();
        } while (pagCam.hasNext() && pagEnt.hasNext());
    }


    // pagina de 10 camiones y 100 entregas
    private void solicitarBache(Page<Camion> pagCam, Page<Entrega> pagEnt){
        if(pagCam.getContent().isEmpty())
            throw new BusinessException("se quiere planificar una ruta sin camiones");
        if(pagEnt.getContent().isEmpty())
            throw new BusinessException("se quiere planificar una ruta sin entregas");;

        PlanRouteResponseDTO res = solicitar(
                pagCam.getContent().stream().map(MapperCamion::toTruckDTO).toList(),
                pagEnt.getContent().stream().map(MapperEntrega::toDeliveryDTO).toList()
        );

        PlanificacionRuta planificacion = new PlanificacionRuta(
                res.requestId(),
                pagEnt.getContent().stream().map(Entrega::getDeliveryCode).toList()
        );

        planificacionRepository.save(planificacion);
    }

    private PlanRouteResponseDTO solicitar(List<TruckDTO> trucks, List<DeliveryDTO> deliveries){
        WarehouseDTO warehouse = new WarehouseDTO(warehouseLatitud, warehouseLongitud, warehouseDireccion);
        PlanRouteRequestDTO request = new PlanRouteRequestDTO(null, null, warehouse, deliveries, trucks, callbackUrl);
        return routeGeneratorClient.solicitarPlanificacion(request);
    }

    private PlanificacionRuta getPlanificacion(Long id) {
        return planificacionRepository.findByIdAndActivoTrue(id).orElseThrow(() -> new ResourceNotFoundException("La planificacion no existe"));
    }
}
