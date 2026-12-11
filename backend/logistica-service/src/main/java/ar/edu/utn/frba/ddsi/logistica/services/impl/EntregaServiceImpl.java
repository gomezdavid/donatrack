package ar.edu.utn.frba.ddsi.logistica.services.impl;


import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.donacionAsignada.DonacionAsignadaDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.ConfirmarEntregaRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.EntregaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.RecepcionResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.filtro.EntregaFiltro;
import ar.edu.utn.frba.ddsi.logistica.events.LogisticaEventPublisher;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.logistica.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mapper.MapperDestino;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mapper.MapperEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mapper.MapperEstado;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logistica.services.EntregaService;
import ar.edu.utn.frba.ddsi.logistica.services.clients.DonacionesClient;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EntregaServiceImpl implements EntregaService {
    private final EntregaRepository entregaRepository;
    private final DonacionesClient donacionesClient;
    private final LogisticaEventPublisher eventPublisher;

    // TODO: llamar los metodos de eventPublisher

    @Override
    public Pagina<EntregaResponse> findAll(EntregaFiltro filtro, Pageable pageable) {
        return Pagina.toDTO(entregaRepository.findAllByActivoTrue(filtro, pageable), MapperEntrega::toResponse);
    }

    @Override
    public EntregaResponse findById(Long id) {
        return MapperEntrega.toResponse(getEntrega(id));
    }

    @Override
    public EntregaResponse create(DonacionAsignadaDTO request) {
        // TODO: validar aca y no en el controller
        //  validar tambien de que haya un id, aca no se settea en null
        if (entregaRepository.findById(request.id()).isPresent())
            throw new BadRequestException("ya existe la entrega");

        Entrega entrega = Entrega.builder()
                .id(request.id())
                .donanteId(request.donanteId())
                .beneficiarioId(request.beneficiarioId())
                .deliveryCode(UUID.randomUUID().toString())
                .direccion(request.direccion())
                .latitud(request.latitud())
                .longitud(request.longitud())
                .pesoKg(request.pesoKg())
                .volumenM3(request.volumenM3())
                .cantidad(request.cantidad())
                .estado(EstadoEntrega.PENDIENTE)
                .camionResponsable(null)
                .imagen(null)
                .build();

        entregaRepository.save(entrega);
        return MapperEntrega.toResponse(entrega);
    }

    @Override
    public void getLastSubDonacionesAsignadas() {
        final int tamano = 50;
        int pagina = 0;
        Pagina<DonacionAsignadaDTO> pag;
        do {
            pag = donacionesClient.obtenerDonacionesAsignadas(pagina, tamano);
            pag.elementos().forEach(d -> {
                if (entregaRepository.findById(d.id()).isEmpty()) {
                    try { create(d); }
                    catch (BadRequestException ignored) { }
                }
            });
            pagina++;
        } while (pagina < pag.totalPag());
    }

    @Override
    public EntregaResponse actualizarEntrega(Long entregaId, ConfirmarEntregaRequest request) {
        Entrega entrega = getEntrega(entregaId);

        System.err.println("Funcionalidad deprecada, no deberia de llamarase!!!");

        if(request.estado().equals(EstadoEntrega.PENDIENTE)) {
            entrega.devolverADeposito();
            eventPublisher.publicarEntregaNoSatisfactoria(entrega, "Devuelta al deposito", true);
        } else if (request.estado().equals(EstadoEntrega.NO_RECIBIDA)){
            entrega.setEstado(request.estado());
            // el motivo lo escribe el chofer: va al historial de la donacion y a la notificacion
            donacionesClient.actualziacionEntrega(
                    entrega.getCamionResponsable(),
                    entrega,
                    request.razon()
            );
            eventPublisher.publicarEntregaNoSatisfactoria(entrega, request.razon(), false);
        } else if (request.estado().equals(EstadoEntrega.ENTREGADA)){
            entrega.setEstado(request.estado());
            donacionesClient.actualziacionEntrega(
                    entrega.getCamionResponsable(),
                    entrega);

            String camionPatente = entrega.getCamionResponsable().getPatente();
            eventPublisher.publicarEntregaRealizada(entrega, camionPatente);
        } else {
            entrega.setEstado(request.estado());
            donacionesClient.actualziacionEntrega(entrega.getCamionResponsable(), entrega);
        }

        entregaRepository.save(entrega);
        return MapperEntrega.toResponse(entrega);
    }

    @Override
    public RecepcionResponse confirmarEntrega(Long entregaId, ConfirmarEntregaRequest request) {
        return confirmarEntrega(entregaId, request, null);
    }

    @Override
    public RecepcionResponse confirmarEntrega(Long entregaId, ConfirmarEntregaRequest request, Long beneficiarioId) {
        Entrega entrega = getEntrega(entregaId);

        // una entidad solo puede responder por las entregas que van a ella
        if(beneficiarioId != null && !beneficiarioId.equals(entrega.getBeneficiarioId()))
            throw new AccessDeniedException("la entrega no esta dirigida a la entidad");
        if(!request.estado().equals(EstadoEntrega.ENTREGADA) && !request.estado().equals(EstadoEntrega.NO_RECIBIDA))
            throw new BadRequestException("no se esta confirmando la entrega");
        if(entrega.getEstado() != EstadoEntrega.EN_TRASLADO)
            throw new BadRequestException("la entrega no se encuentra en translado");

        if(request.estado().equals(EstadoEntrega.NO_RECIBIDA))
            entrega.informarNoRecibida(request.razon());
        else
            entrega.setEstado(request.estado());

        // lo que escribe la entidad (el motivo si no le llego) queda como justificacion en el
        // historial de la donacion, que pasa a "Entrega fallida" o "Entregada"
        RecepcionResponse res = donacionesClient.actualziacionEntrega(entrega.getCamionResponsable(), entrega, request.razon());
        String camionPatente = entrega.getCamionResponsable().getPatente();
        entregaRepository.save(entrega);

        if(request.estado().equals(EstadoEntrega.ENTREGADA))
            eventPublisher.publicarEntregaRealizada(entrega, camionPatente);
        if(request.estado().equals(EstadoEntrega.NO_RECIBIDA))
            eventPublisher.publicarEntregaNoSatisfactoria(entrega, request.razon(), true);
        return res;
    }

    private Entrega getEntrega(Long id){
        return entregaRepository.findByIdAndActivoTrue(id).orElseThrow(() -> new ResourceNotFoundException("La entrega no existe"));
    }
}
