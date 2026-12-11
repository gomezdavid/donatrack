package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.NecesidadFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidad.*;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.commons.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Rubro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.generador.PedidosGenerator;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.NecesidadMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.PaginaMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.UsuarioMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.*;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.asignacion.RankingRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria.SubCategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.SubDonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.necesidad.NecesidadesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.necesidad.PedidosRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications.NecesidadSpecifications;
import ar.edu.utn.frba.ddsi.donaciones.services.NecesidadService;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.AuthClient;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.IncentivoClient;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.NotificacionClient;
import lombok.AllArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class NecesidadServiceImpl implements NecesidadService {
    private final NecesidadesRepository necesidadesRepository;
    private final BeneficiariosRepository beneficiariosRepository;
    private final SubCategoriasRepository subCategoriaRepository;
    private final SubDonacionesRepository subDonacionesRepository;
    private final RankingRepository rankingRepository;
    private final AuthClient authClient;
    private final PedidosRepository pedidosRepository;
    private final IncentivoClient incentivoClient;
    private final NotificacionClient notificacionClient;

    @Override
    public Pagina<NecesidadResponse> findAll(NecesidadFiltro filtro, Pageable pageable) {
        Page<Necesidad> necesidades = necesidadesRepository.findAll(NecesidadSpecifications.from(filtro), pageable);
        completarUsuarios(necesidades.toList());
        return PaginaMapper.toResponse(necesidades, NecesidadMapper::toResponse);
    }

    @Override
    public NecesidadResponse findNecesidadById(Long id, Pageable pageable) {
        Necesidad necesidad = getNecesidad(id);
        Page<Pedido> pedidos = pedidosRepository.findAllByNecesidadIdAndActivoTrue(id, pageable);
        completarUsuarios(List.of(necesidad));
        return NecesidadMapper.toResponse(necesidad, pedidos);
    }

    @Override
    public PedidoResponse findPedidoById(Long id, Pageable pageable) {
        Pedido pedido = getPedido(id);
        Page<SubDonacion> subDonaciones = subDonacionesRepository.findAllByPedidoIdAndActivoTrue(id, pageable);

        return NecesidadMapper.toResponse(pedido, subDonaciones);
    }

    @Override
    public NecesidadResponse create(NecesidadRequestCreate request, Pageable pageable) {
        Beneficiario beneficiario = getBeneficiario(request.beneficiarioId());
        validarFecha(request.fechaFinalizacion());

        Necesidad necesidad = Necesidad.builder()
                .beneficiario(beneficiario).descripcion(request.descripcion())
                .fechaInicio(LocalDate.now()).fechaFinalizacion(request.fechaFinalizacion())
                .estado(EstadoNecesidad.enProceso)
                .build();

        Map<Long, SubCategoria> subCategorias = getUniqueSubCategoriasById(request
                .pedidos()
                .stream()
                .map(PedidoRequestCreate::subCategoriaId)
                .toList()
        );

        PedidosGenerator.generarPedidos(necesidad, request.pedidos(), subCategorias);

        List<Pedido> pedidos = necesidad.getPedidos();

        necesidadesRepository.save(necesidad);
        pedidosRepository.saveAll(pedidos);

        return NecesidadMapper.toResponse(
                necesidad,
                new PageImpl<>(pedidos, pageable, pedidos.size())
        );
    }

    @Override
    public NecesidadResponse update(Long id, NecesidadRequestUpdate request, Pageable pageable) {
        Necesidad necesidad = getNecesidad(id);
        Beneficiario beneficiario = getBeneficiario(request.beneficiarioId());

        necesidad.setFechaModificacion(LocalDateTime.now());
        necesidad.setFechaFinalizacion(request.fechaFinalizacion());
        necesidad.setDescripcion(request.descripcion());
        necesidad.setBeneficiario(beneficiario);

        necesidadesRepository.save(necesidad);
        Page<Pedido> pedidos = pedidosRepository.findAllByNecesidadIdAndActivoTrue(id, pageable);
        return NecesidadMapper.toResponse(necesidad, pedidos);
    }

    @Override
    public PedidoResponse updatePedido(Long id, PedidoRequestUpdate request, Pageable pageable) {
        Pedido pedido = getPedido(id);

        if(request.objetivo() < pedido.getCantidadActual())
            throw new BusinessException("no se puede modificar a una cantidad objetivo menor que la actual");

        pedido.setFechaModificacion(LocalDateTime.now());
        pedido.setCantidadObjetivo(request.objetivo());

        pedidosRepository.save(pedido);
        Page<SubDonacion> subDonaciones = subDonacionesRepository.findAllByPedidoIdAndActivoTrue(id, pageable);
        return NecesidadMapper.toResponse(pedido, subDonaciones);
    }

    @Override
    @Transactional
    public PedidoResponse asignarSubDonacion(Long id, AsignacionPedidoRequest request, Pageable pageable) {
        Pedido pedido = getPedido(id);
        Usuario usuario = getUsuario(request.usuarioId());
        SubDonacion subDonacion = getSubDonacion(request.subDonacionId());

        LocalDateTime ahora = LocalDateTime.now();
        pedido.setFechaModificacion(ahora);
        subDonacion.setFechaModificacion(ahora);

        pedido.asignarSubDonacion(subDonacion);
        subDonacion.cambiarEstado(EstadoDonacion.Asignado, usuario.getId(),
                usuario.getUsername() + " asigno la subdonacion a un pedido", null, ahora);

        Necesidad necesidad = pedido.getNecesidad();

        if(necesidad.seCumpleObjetivo() && !necesidad.esRecurrente())
            finalizarNecesidad(necesidad);

        Beneficiario beneficiario = necesidad.getBeneficiario();
        beneficiario.registrarNuevaDonacion();

        beneficiariosRepository.save(beneficiario);
        pedidosRepository.save(pedido);
        subDonacionesRepository.save(subDonacion);
        rankingRepository.desactivarPorSubDonacionIds(Set.of(subDonacion.getId()));

        incentivoClient.NotificarAsignacion(subDonacion);
        notificacionClient.NotificarAsignacion(
                subDonacion.getDonacion().getDonante().getId(),
                beneficiario.getId(),
                subDonacion);

        Page<SubDonacion> subDonaciones = subDonacionesRepository.findAllByPedidoIdAndActivoTrue(id, pageable);
        return NecesidadMapper.toResponse(pedido, subDonaciones);
    }

    @Override
    @Transactional
    public PedidoResponse eliminarSubDonacion(Long id1, Long id2, Pageable pageable) {
        Pedido pedido = getPedido(id1);
        SubDonacion subDonacion = getSubDonacion(id2);

        LocalDateTime ahora = LocalDateTime.now();
        pedido.setFechaModificacion(ahora);
        subDonacion.setFechaModificacion(ahora);

        // primero el estado: si ya salio en una ruta no se puede sacar del pedido
        subDonacion.cambiarEstado(EstadoDonacion.Deposito, null,
                "se quito la subdonacion del pedido", null, ahora);
        pedido.eliminarSubDonacion(subDonacion);

        pedidosRepository.save(pedido);
        subDonacionesRepository.save(subDonacion);

        Page<SubDonacion> subDonaciones = subDonacionesRepository.findAllByPedidoIdAndActivoTrue(id1, pageable);
        return NecesidadMapper.toResponse(pedido, subDonaciones);
    }

    @Override
    public void reiniciarVencidas() {
        LocalDate hoy = LocalDate.now();
        Pageable pageable = PageRequest.of(0, 50);
        Page<Necesidad> page;

        do {
            page = necesidadesRepository.findBeforeFecha(EstadoNecesidad.enProceso, hoy, pageable);
            page.getContent().forEach(this::finalizarNecesidad);
            pageable = page.nextPageable();
        } while (page.hasNext());
    }

    @Override
    public List<EstadoNecesidad> findAllEstados() {
        return new ArrayList<EstadoNecesidad>(EnumSet.allOf(EstadoNecesidad.class));
    }

    private void finalizarNecesidad(Necesidad necesidad) {
        Optional<Necesidad> nuevaNecesidad = necesidad.finalizar();
        nuevaNecesidad.ifPresent(nueva -> {
            necesidadesRepository.save(nueva);
            pedidosRepository.saveAll(nueva.getPedidos());
        });
        necesidadesRepository.save(necesidad);
    }

    private void completarUsuarios(List<Necesidad> necesidades) {
        Map<Long, Beneficiario> distintos = necesidades.stream()
                .map(Necesidad::getBeneficiario)
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Beneficiario::getId, Function.identity(), (a, b) -> a));

        Map<Long, Usuario> usuarios = new HashMap<>();
        distintos.keySet().forEach(id ->
                usuarios.put(id, UsuarioMapper.toEntity(authClient.getUsuario(id))));


        necesidades.forEach(n -> {
            Beneficiario b = n.getBeneficiario();
            if (b != null) b.setUsuario(usuarios.get(b.getId()));
        });
    }


    private Necesidad getNecesidad(long id){
        return necesidadesRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("la necesidad no existe"));
    }

    private Beneficiario getBeneficiario(long id){
        Beneficiario beneficiario = beneficiariosRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("El Beneficiario no existe"));
        beneficiario.setUsuario(UsuarioMapper.toEntity(authClient.getUsuario(beneficiario.getId())));
        return beneficiario;
    }

    private SubCategoria getSubcategoria(long id){
        return subCategoriaRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("la subCategoria no existe"));
    }

    private SubDonacion getSubDonacion(long id){
        return subDonacionesRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("la subDonación no existe"));
    }

    private Usuario getUsuario(Long id) {
        return UsuarioMapper.toEntity(authClient.getUsuario(id));
    }

    private Pedido getPedido(Long id) {
        return pedidosRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("el pedido no existe"));
    }

    private Map<Long, SubCategoria> getUniqueSubCategoriasById(List<Long> ids) {
        Set<Long> idUnicos = new HashSet<>(ids);
        List<SubCategoria> subCategorias = subCategoriaRepository.findAllByIdInAndActivoTrue(new HashSet<>(ids));

        if(idUnicos.size() != subCategorias.size())
            throw new BadRequestException("Hay un Id de subCategoria inválido");

        return subCategorias.stream().collect(Collectors.toMap(SubCategoria::getId, s -> s));
    }

    private void validarFecha(LocalDate fecha){
        if(fecha != null && fecha.isBefore(LocalDate.now()))
            throw new BusinessException("no se puede tener una necesidad para el pasado");
    }
}
