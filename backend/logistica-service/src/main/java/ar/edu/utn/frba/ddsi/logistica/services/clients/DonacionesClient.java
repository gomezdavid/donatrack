package ar.edu.utn.frba.ddsi.logistica.services.clients;

import ar.edu.utn.frba.ddsi.commons.auth.clients.PrivateServerApiCaller;
import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.donacionAsignada.DonacionAsignadaDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.donacionAsignada.NuevoEstadoRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.RecepcionResponse;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mapper.MapperEstado;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Destino;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Ruta;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.*;

@Component
@RequiredArgsConstructor
public class DonacionesClient {

    private final Map<Long, NuevoEstadoRequest> inicioFallido     = new HashMap<>();
    private final Map<Long, NuevoEstadoRequest> recibidoFallido   = new HashMap<>();
    private final Map<Long, NuevoEstadoRequest> noRecibidoFallido = new HashMap<>();
    // ListoEntrega se manda al crear la ruta: si donaciones no responde, se reintenta despues
    private final Map<Long, NuevoEstadoRequest> listoFallido      = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<Long, NuevoEstadoRequest> depositoFallido   = new java.util.concurrent.ConcurrentHashMap<>();

    private final PrivateServerApiCaller caller;

    @Value("${donaciones.base-url:http://localhost:8080}")
    private String baseUrl;

    public void inicioTranslado(Ruta ruta){
        List<Entrega> entregas = ruta.getDestinos().stream().map(Destino::getEntrega).toList();
        entregas.forEach(e -> {actualizarEntrega(e.getId(), MapperEstado.toEstadoDTO(ruta.getCamion(), e));});
    }

    public void avisarDeposito(List<Entrega> entregas, Camion camion){
        entregas.forEach(e -> {actualizarEntrega(e.getId(), MapperEstado.toEstadoDTO(camion, e));});
    }

    public RecepcionResponse actualziacionEntrega(Camion camion, Entrega entrega){
        return actualizarEntrega(entrega.getId(), MapperEstado.toEstadoDTO(camion, entrega));
    }

    public RecepcionResponse actualziacionEntrega(Camion camion, Entrega entrega, String razon){
        return actualizarEntrega(entrega.getId(), MapperEstado.toEstadoDTO(camion, entrega, razon));
    }

    public Pagina<DonacionAsignadaDTO> obtenerDonacionesAsignadas(int pagina, int tamano) {
        final URI url = UriComponentsBuilder
                .fromUriString(baseUrl + "/donaciones/entregables")
                .queryParam("page", pagina)
                .queryParam("size", tamano)
                .build().toUri();
        try {
            return caller.get(url, new ParameterizedTypeReference<Pagina<DonacionAsignadaDTO>>(){});
        } catch (RuntimeException e) {
            // el caller de common-lib no tira RestClientException sino sus propias excepciones
            System.err.println("[DonacionesClient] error al obtener donaciones: {}" + e.getMessage());
            return new Pagina<DonacionAsignadaDTO>(List.of(), 0, 0, 0);
        }
    }

    // al crear la ruta las donaciones pasan a "Lista para entregar". Si donaciones esta caida no se
    // frena la planificacion: el estado queda en la cola y sale en el proximo reintento
    public void listoParaEntrega(Ruta ruta){
        for (Destino destino : ruta.getDestinos()) {
            Entrega entrega = destino.getEntrega();
            NuevoEstadoRequest request = MapperEstado.toEstadoDTO(ruta.getCamion(), entrega);
            try {
                actualizarEntrega(entrega.getId(), request);
            } catch (RuntimeException e) {
                listoFallido.put(entrega.getId(), request);
            }
        }
    }

    private RecepcionResponse actualizarEntrega(Long id, NuevoEstadoRequest entrega){
        final URI url = UriComponentsBuilder
                .fromUriString(baseUrl + "/donaciones/subdonaciones/" + id + "/estado")
                .build().toUri();
        try {
            RecepcionResponse res = caller.post(url, entrega, RecepcionResponse.class);
            obtenerCola(entrega).remove(id);
            return res;
        } catch (RestClientException ex) {
            obtenerCola(entrega).put(id, entrega);
            throw new BusinessException(ex.getMessage());
        } catch (Exception e) {
            throw new BusinessException(e.getMessage());
        }
    }

    private Map<Long, NuevoEstadoRequest> obtenerCola(NuevoEstadoRequest entrega){
        switch (entrega.estado()){
            case ListoEntrega -> { return listoFallido; }
            case EnTraslado -> { return inicioFallido; }
            case Entregado -> { return recibidoFallido; }
            case EntregaFallida -> { return noRecibidoFallido; }
            case Asignado -> {return depositoFallido;}
            default -> throw new BusinessException("se esta intentando actualizar un estado invalido");
        }
    }

    public void reintentarFallidos() {
        Map<Long, NuevoEstadoRequest> inicioCopy = new HashMap<>(inicioFallido);
        Map<Long, NuevoEstadoRequest> depositoCopy = new HashMap<>(depositoFallido);
        Map<Long, NuevoEstadoRequest> recibidoCopy = new HashMap<>(recibidoFallido);
        Map<Long, NuevoEstadoRequest> noRecibidoCopy = new HashMap<>(noRecibidoFallido);
        Map<Long, NuevoEstadoRequest> listoCopy = new HashMap<>(listoFallido);

        try {
            listoCopy.forEach(this::actualizarEntrega);
            inicioCopy.forEach(this::actualizarEntrega);
            recibidoCopy.forEach(this::actualizarEntrega);
            noRecibidoCopy.forEach(this::actualizarEntrega);
            depositoCopy.forEach(this::actualizarEntrega);
        } catch (Exception e) {
            System.err.println("donacion-service sigue caido");
        }
    }
}