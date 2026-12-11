package ar.edu.utn.frba.ddsi.logistica.services.impl;

import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionCreateRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionUpdateRequest;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.logistica.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.EstadoCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mapper.MapperCamion;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.services.CamionService;
import ar.edu.utn.frba.ddsi.logistica.services.clients.AuthClient;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@AllArgsConstructor
@Service
public class CamionServiceImpl implements CamionService {

    private final CamionRepository camionRepository;
    private final AuthClient authClient;
    @Override
    public CamionResponse create(CamionCreateRequest camion) {
        validar(camion);
        authClient.validarUsuarioExiste(camion.usuarioId());

        if (camionRepository.findByUsuarioIdAndActivoTrue(camion.usuarioId()).isPresent())
            throw new BusinessException("El usuario ya tiene un camion activo");

        if (camionRepository.findByPatenteAndActivoTrue(camion.patente()).isPresent())
            throw new BusinessException("Ya existe un camion con esta patente");

        Camion nuevoCamion = Camion.builder()
                .patente(camion.patente())
                .usuarioId(camion.usuarioId())
                .capacidadDeVolumen(camion.capacidadDeVolumen())
                .altura(camion.altura())
                .capacidadDeCarga(camion.capacidadDeCarga())
                .estado(EstadoCamion.DISPONIBLE)
                .build();

        camionRepository.save(nuevoCamion);
        return MapperCamion.toResponse(nuevoCamion);
    }

    public Pagina<CamionResponse> findAll(Pageable pageable)   {
        return Pagina.toDTO(camionRepository.findAllByActivoTrue(pageable), MapperCamion::toResponse);
    }

    @Override
    public CamionResponse findById(Long usuarioId) {
        return MapperCamion.toResponse(getCamion(usuarioId));

    }

    @Override
    public CamionResponse update(Long usuarioId, CamionUpdateRequest camion) {
        validarUpdate(camion);
        Camion camionActualizado = getCamion(usuarioId);

        Long nuevoUsuarioId = camion.usuarioId();
        if (!nuevoUsuarioId.equals(usuarioId)) {
            authClient.validarUsuarioExiste(nuevoUsuarioId);
            if (camionRepository.findByUsuarioIdAndActivoTrue(nuevoUsuarioId).isPresent())
                throw new BusinessException("El usuario ya tiene un camion activo");
            camionActualizado.setUsuarioId(nuevoUsuarioId);
        }

        camionActualizado.setAltura(camion.altura());
        camionActualizado.setCapacidadDeCarga(camion.capacidadDeCarga());
        camionActualizado.setCapacidadDeVolumen(camion.capacidadDeVolumen());

        camionRepository.save(camionActualizado);
        return MapperCamion.toResponse(camionActualizado);
    }
    @Override
    public void delete(Long usuarioId) {
        Camion camion = getCamion(usuarioId);
        camion.setActivo(false);
        camionRepository.save(camion);
    }
    
    public Camion getCamion(Long usuarioId) {
        return camionRepository.findByUsuarioIdAndActivoTrue(usuarioId).orElseThrow(()-> new ResourceNotFoundException("El camión buscado no existe"));
    }

    private void validar(CamionCreateRequest camion) {
        if (camion.altura() <= 0)
            throw new BusinessException("La altura debe ser mayor a 0");
        if (camion.capacidadDeVolumen() <= 0)
            throw new BusinessException("La capacidad de volumen debe ser mayor a 0");
        if (camion.capacidadDeCarga() <= 0)
            throw new BusinessException("La capacidad de carga debe ser mayor a 0");
        if(!camion.patente().matches("^(?:[A-Z]{3}\\d{3}|[A-Z]{2}\\d{3}[A-Z]{2})$"))
            throw new BusinessException("La patente no es valida");
    }

    private void validarUpdate(CamionUpdateRequest camion) {
        if (camion.altura() <= 0)
            throw new BusinessException("La altura debe ser mayor a 0");
        if (camion.capacidadDeVolumen() <= 0)
            throw new BusinessException("La capacidad de volumen debe ser mayor a 0");
        if (camion.capacidadDeCarga() <= 0)
            throw new BusinessException("La capacidad de carga debe ser mayor a 0");
    }
}
