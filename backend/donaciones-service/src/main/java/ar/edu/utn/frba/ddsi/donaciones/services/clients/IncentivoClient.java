package ar.edu.utn.frba.ddsi.donaciones.services.clients;

import ar.edu.utn.frba.ddsi.commons.auth.clients.PrivateServerApiCaller;
import ar.edu.utn.frba.ddsi.donaciones.dto.clients.NewDonanteRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.clients.SubDonacionRequest;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.DonacionMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.DonanteMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// incentivos tambien pide token, va el de servicio
@Component
@RequiredArgsConstructor
public class IncentivoClient {
    private static final Logger log = LoggerFactory.getLogger(IncentivoClient.class);

    private final PrivateServerApiCaller apiCaller;

    // los usan a la vez los requests, el job de reintento y los hilos de avisos del importador
    private final Set<SubDonacion> subDonacionesFallidas  = ConcurrentHashMap.newKeySet();
    private final Set<Donante>     nuevosDonantesFallidos = ConcurrentHashMap.newKeySet();

    @Value("${incentivos.base-url:http://localhost:8082}")
    private String baseUrl;

    public void NotificarAsignacion(SubDonacion subDonacion) {
        final String url = baseUrl + "/incentivos-service/donantes/" + subDonacion.getDonacion().getDonante().getId() + "/donaciones";

        SubDonacionRequest req = DonacionMapper.toSubDonacionRequest(subDonacion);

        try {
            apiCaller.post(URI.create(url), req, Void.class);
            subDonacionesFallidas.remove(subDonacion);
        } catch (RuntimeException e) {
            // antes se guardaba sin avisar: ahora queda en el log por que fallo
            log.warn("No se pudo avisar a incentivos la asignacion de la subdonacion {}, se reintenta: {}",
                    subDonacion.getId(), e.getMessage());
            subDonacionesFallidas.add(subDonacion);
        }
    }

    public void NotificarNuevoDonante(Donante donante) {
        final String url = baseUrl + "/incentivos-service/donantes";
        NewDonanteRequest req = DonanteMapper.toNewDonanteRequest(donante);

        try {
            apiCaller.post(URI.create(url), req, Void.class);
            nuevosDonantesFallidos.remove(donante);
        }
        catch (RuntimeException e) {
            log.warn("No se pudo avisar a incentivos el alta del donante {}, se reintenta: {}",
                    donante.getId(), e.getMessage());
            nuevosDonantesFallidos.add(donante);
        }
    }

    public void reintentarFallidos() {
        Set<Donante> donCopy = new HashSet<>(nuevosDonantesFallidos);
        for (Donante don : donCopy)
            NotificarNuevoDonante(don);

        Set<SubDonacion> subCopy = new HashSet<>(subDonacionesFallidas);
        for (SubDonacion sub : subCopy)
            NotificarAsignacion(sub);
    }
}
