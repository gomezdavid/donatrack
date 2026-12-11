package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.*;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.*;
import ar.edu.utn.frba.ddsi.commons.exceptions.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.handler.DonanteHandler;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.*;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.DonantesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications.DonanteSpecifications;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.SubDonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.DonanteService;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.AuthClient;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.GeorefNoDisponibleException;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.GobArApiCaller;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.IncentivoClient;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.NotificacionClient;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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

@Service
@AllArgsConstructor
public class DonanteServiceImpl implements DonanteService {
    private static final Logger log = LoggerFactory.getLogger(DonanteServiceImpl.class);

    private final DonantesRepository   donantesRepository;
    private final AuthClient authClient;
    private final GobArApiCaller gobApiCaller;
    private final SubDonacionesRepository subDonacionesRepository;

    private final IncentivoClient    incentivoClient;
    private final NotificacionClient notificacionClient;

    private final List<DonanteHandler> donanteHandlers;

    @Override
    public Pagina<DonanteResponse> findAll(Pageable pageable) {
        Page<Donante> page = donantesRepository.findAllByActivoTrue(pageable);
        asignarUsuarios(page.getContent(), pageable);
        return PaginaMapper.toResponse(page, DonanteMapper::toResponse);
    }

    @Override
    public Pagina<DonanteResponse> findAll(String q, Pageable pageable) {
        if (q == null || q.isBlank())
            return findAll(pageable);

        Page<Donante> page = donantesRepository.findAll(DonanteSpecifications.buscar(q.trim()), pageable);
        asignarUsuarios(page.getContent(), pageable);
        return PaginaMapper.toResponse(page, DonanteMapper::toResponse);
    }

    @Override
    public DonanteResponse findById(Long id) {
        Donante donante = getDonante(id);
        return getDonanteHandler(donante.getTipoDonante()).toResponse(donante);
    }

    @Override
    public DonanteResponse findByUsername(String username) {
        Usuario usuario = UsuarioMapper.toEntity(authClient.getUsuario(username));
        if(!Rol.DONANTE.equals(usuario.getRol()))
            throw new ResourceNotFoundException("el donante no existe");
        Donante donante = donantesRepository.findByIdAndActivoTrue(usuario.getId()).orElseThrow(()->new ResourceNotFoundException("el donante no existe"));
        donante.setUsuario(usuario);
        return getDonanteHandler(donante.getTipoDonante()).toResponse(donante);
    }

    // transaccional: el donante y los eventos del outbox (alta del destinatario y bienvenida)
    // se guardan juntos o no se guarda nada
    @Override
    @Transactional
    public DonanteResponse create(DonanteRequestCreate request) {
        // todo lo que puede rechazar el pedido va antes de crear el usuario: el usuario vive en
        // auth, y si el alta se corta despues queda un usuario que entra pero no tiene donante
        DireccionDTO direccion = getDireccion(request.direccion());
        DonanteHandler handler = getDonanteHandler(request.tipoDonante());
        Usuario usuario = createUsuario(request.usuario());
        Donante donante = handler.crear(request, usuario, direccion);

        donante.setId(usuario.getId());
        donantesRepository.save(donante);

        notificacionClient.NuevoDestinatario(usuario, List.of(new ContactoDTO(TipoContacto.EMAIL, donante.getMail())));
        incentivoClient.NotificarNuevoDonante(donante);

        if(request.bienvenida() != null && request.bienvenida())
            notificacionClient.NotificarBienvenida(donante);

        return handler.toResponse(donante);
    }

    @Override
    public DonanteResponse update(Long id, DonanteRequestUpdate request) {
        Donante donante = getDonante(id);

        donante.setFechaModificacion(LocalDateTime.now());
        getDonanteHandler(donante.getTipoDonante()).actualizar(donante, request);

        if (request.direccion() != null) {
            DireccionDTO direccion = getDireccion(request.direccion());
            donante.setDireccion(DireccionMapper.toEntity(direccion));
        }

        donantesRepository.save(donante);
        return getDonanteHandler(donante.getTipoDonante()).toResponse(donante);
    }

    @Override
    public void delete(Long id) {
        Donante donante = getDonante(id);

        donante.setActivo(false);
        donante.setFechaBaja(LocalDateTime.now());
        donantesRepository.save(donante);
    }

    @Override
    public DonanteResponse agregarRepresentante(Long id, RepresentanteRequest request) {
        Donante donante       = getDonante(id);
        Donante representante = getDonante(request.id());

        donante.agregarRepresentante(representante);
        donantesRepository.save(representante);
        return DonanteMapper.toResponse(donante, donante.getRepresentantes());
    }

    @Override
    public DonanteResponse quitarRepresentante(Long id1, Long id2) {
        Donante donante       = getDonante(id1);
        Donante representante = getDonante(id2);

        donante.quitarRepresentante(representante);
        donantesRepository.save(representante);
        return getDonanteHandler(donante.getTipoDonante()).toResponse(donante);
    }

    @Override
    public Pagina<SubDonacionResponse> findSubDonacionesByDonante(Long id, Pageable pageable) {
        return PaginaMapper.toResponse(
                subDonacionesRepository.findByDonanteIdOrRepresentanteIdAndActivoTrue(id, pageable),
                DonacionMapper::toResponse
        );
    }

    // el outbox exige una transaccion abierta para registrar los avisos
    @Override
    @Transactional
    public void notificarInactivos(Long dias) {
        LocalDate fecha = LocalDate.now().minusDays(dias);
        Pageable pageable = PageRequest.of(0, 25);
        Page<Donante> page;
        do {
            page = donantesRepository.findAllByUltimaDonacionRealizadaBefore(fecha, pageable);
            page.getContent().forEach(notificacionClient::NotificarInactividad);
            pageable = page.nextPageable();
        } while (page.hasNext());
    }

    @Override
    public List<Rubro> findAllRubros() {
        return new ArrayList<>(EnumSet.allOf(Rubro.class));
    }

    @Override
    public List<TipoOrganizacion> findAllOrganizaciones() {
        return new ArrayList<>(EnumSet.allOf(TipoOrganizacion.class));
    }

    /****************************
     *          UTILS           *
     ****************************/

    private Donante getDonante(Long id){
        Donante donante = donantesRepository.findByIdAndActivoTrue(id).orElseThrow(()->new ResourceNotFoundException("el donante no existe"));
        donante.setUsuario(UsuarioMapper.toEntity(authClient.getUsuario(donante.getId())));
        return donante;
    }

    private DonanteHandler getDonanteHandler(TipoDonante tipo) {
        return donanteHandlers.stream()
                .filter(h -> h.getTipo() == tipo)
                .findFirst()
                .orElseThrow(() -> new BusinessException("El tipo de donante es inválido"));
    }

    // la direccion se valida contra georef, que es una api externa. si georef esta caida el alta
    // sigue igual: se guarda la direccion como la escribieron y sin coordenadas (las del donante
    // no las usa nadie, las rutas y el mapa se arman con las de la entidad). si georef respondio
    // y no la encontro, la direccion esta mal
    private DireccionDTO getDireccion(DireccionRequest request) {
        if (request == null || request.provincia() == null || request.provincia().isBlank()
                || request.calle() == null || request.calle().isBlank() || request.altura() == null)
            throw new BadRequestException("La dirección, provincia o altura es inválida");

        DireccionDTO dir;
        try {
            dir = gobApiCaller.getCalle(request);
        } catch (GeorefNoDisponibleException e) {
            log.warn("georef no disponible, la direccion se guarda sin coordenadas: {}", e.getMessage());
            return new DireccionDTO(
                    request.calle().trim() + " " + request.altura() + ", " + request.provincia().trim(), null, null);
        }

        if(dir == null || dir.longitud() == null || dir.latitud() == null || dir.direccion() == null)
            throw new BadRequestException("La dirección, provincia o altura es inválida");
        return dir;
    }

    private Usuario createUsuario(UsuarioRequest request){
        Usuario usuario = UsuarioMapper.toEntity(
                authClient.crearUsuario(request, Rol.DONANTE, List.of())
        );
        // auth ya no devuelve la contraseña: la del mail de bienvenida es la que mandamos al crearlo
        usuario.setContrasena(request.contrasena());
        return usuario;
    }

    private void asignarUsuarios(List<Donante> donantes, Pageable pageable) {
        if (donantes.isEmpty()) return;

        List<Long> ids = donantes.stream().map(Donante::getId).toList();
        Pagina<UsuarioResponse> respuesta = authClient.getUsuarios(ids, pageable);

        Map<Long, Usuario> usuariosPorId = respuesta.elementos().stream()
                .collect(Collectors.toMap(
                        UsuarioResponse::id,
                        UsuarioMapper::toEntity,
                        (a, b) -> a // por si viniera un id duplicado
                ));

        donantes.forEach(donante -> {
            Usuario usuario = usuariosPorId.get(donante.getId());
            if (usuario == null)
                throw new ResourceNotFoundException("No se encontró el usuario de uno de los donantes");
            donante.setUsuario(usuario);
        });
    }
}
