package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.BeneficiarioRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.BeneficiarioRequestUpdate;
import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.CoorDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.BeneficiarioFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidad.NecesidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.*;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.commons.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Contactos;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.TipoContacto;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.BeneficiariosRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.necesidad.NecesidadesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications.BeneficiarioSpecifications;
import ar.edu.utn.frba.ddsi.donaciones.services.BeneficiarioService;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.AuthClient;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.GeorefNoDisponibleException;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.GobArApiCaller;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.NotificacionClient;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@AllArgsConstructor
@Service
public class BeneficiarioServiceImpl implements BeneficiarioService {
    private final BeneficiariosRepository   beneficiariosRepository;
    private final AuthClient                authClient;
    private final NecesidadesRepository     necesidadesRepository;

    private final NotificacionClient notificacionClient;

    private final GobArApiCaller apiCaller;

    @Override
    public Pagina<BeneficiarioResponse> findAll(BeneficiarioFiltro filtro, Pageable pageable) {
        Page<Beneficiario> page = beneficiariosRepository.findAll(BeneficiarioSpecifications.from(filtro), pageable);
        asignarUsuarios(page.getContent(), pageable);
        return PaginaMapper.toResponse(page, BeneficiarioMapper::toResponse);
    }

    @Override
    public BeneficiarioResponse findById(Long id) {
        return BeneficiarioMapper.toResponse(getBeneficiario(id));
    }

    // transaccional: la entidad y el alta del destinatario en el outbox se guardan juntos
    @Override
    @Transactional
    public BeneficiarioResponse create(BeneficiarioRequestCreate request) {
        DireccionDTO direccion = getDireccion(request.direccion(), request.coordenada());
        Usuario usuario = createUsuario(request.usuario());

        Beneficiario beneficiario = Beneficiario.builder()
                .direccion(DireccionMapper.toEntity(direccion))
                .usuario(usuario)
                .razonSocial(request.razon())
                .tipoEntidad(request.tipoEntidad())
                .cantActual(0L)
                .cantAnterior(0L)
                .ultimaDonacionRecibida(LocalDate.now())
                .build();

        beneficiario.setId(usuario.getId());
        beneficiariosRepository.save(beneficiario);

        // el primero queda como predeterminado: el mail, que es el que siempre llega
        notificacionClient.NuevoDestinatario(usuario, List.of(
                new ContactoDTO(TipoContacto.EMAIL, request.mail().trim()),
                new ContactoDTO(TipoContacto.SMS, Contactos.normalizarTelefono(request.telefono()))
        ));

        return BeneficiarioMapper.toResponse(beneficiario);
    }

    @Override
    public BeneficiarioResponse update(Long id, BeneficiarioRequestUpdate request) {
        Beneficiario beneficiario = getBeneficiario(id);

        beneficiario.setFechaModificacion(LocalDateTime.now());

        if(request.direccion() != null) {
            DireccionDTO direccion = getDireccion(request.direccion(), null);
            beneficiario.setDireccion(DireccionMapper.toEntity(direccion));
        }

        beneficiario.setRazonSocial(request.razon());
        beneficiario.setTipoEntidad(request.tipoEntidad());

        beneficiariosRepository.save(beneficiario);
        return BeneficiarioMapper.toResponse(beneficiario);
    }

    @Override
    public List<TipoEntidad> findAllTiposEntidad() {
        return new ArrayList<TipoEntidad>(EnumSet.allOf(TipoEntidad.class));
    }

    @Override
    public Pagina<NecesidadResponse> findNecesidadesByBeneficiarioId(Long id, Pageable pageable) {
        return PaginaMapper.toResponse(
                necesidadesRepository.findByBeneficiarioIdAndActivoTrue(id, pageable),
                NecesidadMapper::toResponse
        );
    }

    /****************************
     *          UTILS           *
     ****************************/

    private Beneficiario getBeneficiario(Long id) {
        Beneficiario beneficiario = beneficiariosRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("El Beneficiario no existe"));
        beneficiario.setUsuario(UsuarioMapper.toEntity(authClient.getUsuario(beneficiario.getId())));
        return beneficiario;
    }

    private Usuario createUsuario(UsuarioRequest request){
        return UsuarioMapper.toEntity(authClient.crearUsuario(request, Rol.BENEFICIARIO, List.of()));
    }


    // a diferencia del donante, la entidad no se da de alta sin coordenadas: con ellas se arman
    // las rutas de los camiones y el mapa. si georef esta caida se avisa y se reintenta despues
    private DireccionDTO getDireccion(DireccionRequest request, CoorDTO cd) {
        DireccionDTO dir;
        try {
            dir = apiCaller.getCalle(request);
        } catch (GeorefNoDisponibleException e) {
            if(cd == null)
                throw new BusinessException("el sistema georef se encuentra caido, por favor intente mas tarde");
            if(cd.direccion() == null || cd.direccion().isBlank() || cd.latitud() == null || cd.longitud() == null)
                throw new BadRequestException("La dirección, latitud y longitud son obligatorias");
            return new DireccionDTO(cd.direccion(), cd.latitud(), cd.longitud());
        }
        if(dir == null || dir.longitud() == null || dir.latitud() == null || dir.direccion() == null)
            throw new BadRequestException("La dirección, provincia o altura es inválida");
        return dir;
    }


    private void asignarUsuarios(List<Beneficiario> beneficiarios, Pageable pageable) {
        if (beneficiarios.isEmpty()) return;

        List<Long> ids = beneficiarios.stream().map(Beneficiario::getId).toList();
        Pagina<UsuarioResponse> respuesta = authClient.getUsuarios(ids, pageable);

        Map<Long, Usuario> usuariosPorId = respuesta.elementos().stream()
                .collect(Collectors.toMap(
                        UsuarioResponse::id,
                        UsuarioMapper::toEntity,
                        (a, b) -> a // por si viniera un id duplicado
                ));

        beneficiarios.forEach(donante -> {
            Usuario usuario = usuariosPorId.get(donante.getId());
            if (usuario == null)
                throw new ResourceNotFoundException("No se encontró el usuario de uno de los beneficiarios");
            donante.setUsuario(usuario);
        });
    }
}
