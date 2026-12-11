package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.ParametrosMatchmakingRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.ParametrosMatchmakingResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.ParametrosMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.asignacion.ParametrosMatchmakingRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.ParametrosMatchmakingService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@AllArgsConstructor
@Service
public class ParametrosMatchmakingServiceImpl implements ParametrosMatchmakingService {

    private final ParametrosMatchmakingRepository repository;

    @Override
    public ParametrosMatchmaking vigentes() {
        // hasta que el admin los cambie por primera vez valen los de la consigna
        return repository.findFirstByActivoTrueOrderByIdDesc().orElseGet(ParametrosMatchmaking::porDefecto);
    }

    @Override
    public ParametrosMatchmakingResponse obtener() {
        return toResponse(vigentes());
    }

    @Override
    @Transactional
    public ParametrosMatchmakingResponse actualizar(ParametrosMatchmakingRequest request, String usuario) {
        if (request == null)
            throw new BadRequestException("faltan los parámetros");

        ParametrosMatchmaking parametros = vigentes();
        parametros.actualizar(request.pesoTextual(), request.pesoVolumen(), request.pesoTipo(), request.factorSuavizado());
        parametros.setFechaModificacion(LocalDateTime.now());
        parametros.setUsuarioModificacion(usuario);

        return toResponse(repository.save(parametros));
    }

    private ParametrosMatchmakingResponse toResponse(ParametrosMatchmaking p) {
        return new ParametrosMatchmakingResponse(
                p.getPesoTextual(), p.getPesoVolumen(), p.getPesoTipo(), p.getFactorSuavizado(),
                p.getId() == null, p.getFechaModificacion(), p.getUsuarioModificacion());
    }
}
