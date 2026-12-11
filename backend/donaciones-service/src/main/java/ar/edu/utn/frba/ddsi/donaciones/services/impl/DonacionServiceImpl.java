package ar.edu.utn.frba.ddsi.donaciones.services.impl;


import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.*;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.DonacionFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.SubDonacionFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.commons.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.generador.SubDonacionesGenerator;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.DonacionMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.PaginaMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.UsuarioMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.*;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria.SubCategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.BienesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.DonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.HistorialEstadoDonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.SubDonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.necesidad.PedidosRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications.DonacionSpecifications;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications.SubDonacionSpecifications;
import ar.edu.utn.frba.ddsi.donaciones.services.DonacionService;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.AuthClient;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.IncentivoClient;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.NotificacionClient;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;


@Service
@AllArgsConstructor
public class DonacionServiceImpl implements DonacionService {

	private final DonantesRepository donantesRepository;
	private final DonacionesRepository donacionesRepository;
	private final SubDonacionesRepository subDonacionesRepository;
	private final BienesRepository bienesRepository;
	private final HistorialEstadoDonacionesRepository historialEstadoDonacionesRepository;
	private final PedidosRepository pedidosRepository;

	private final SubCategoriasRepository subCategoriaRepository;
	private final AuthClient authClient;

	private final IncentivoClient incentivoClient;
	private final NotificacionClient notificacionClient;


	@Override
	public Pagina<DonacionResponse> findAllDonaciones(DonacionFiltro filtro, Pageable pageable) {
		Page<Donacion> donaciones = donacionesRepository.findAll(DonacionSpecifications.from(filtro), pageable);
		return PaginaMapper.toResponse(donaciones, DonacionMapper::toResponse);
	}

	@Override
	public Pagina<SubDonacionResponse> findAllSubDonaciones(SubDonacionFiltro filtro, Pageable pageable) {
		Page<SubDonacion> donaciones = subDonacionesRepository.findAll(SubDonacionSpecifications.from(filtro), pageable);
		Map<Long, LocalDate> vencimientos = vencimientosPor(
				donaciones.getContent().stream().map(SubDonacion::getId).toList()
		);
		return PaginaMapper.toResponse(donaciones, s -> DonacionMapper.toResponse(s, vencimientos));
	}

	@Override
	public DonacionResponse findDonacionById(Long id, Pageable pageable) {
		Donacion donacion = getDonacion(id);
		Page<SubDonacion> subDonaciones = subDonacionesRepository.findAllByDonacionIdAndActivoTrue(id, pageable);

		return DonacionMapper.toResponse(donacion, subDonaciones);
	}

	@Override
	public SubDonacionResponse findSubDonacionById(Long id, Pageable bienesPageable, Pageable estadosPageable) {
		SubDonacion subDonacion = getSubDonacion(id);

		Page<Bien> bienes = bienesRepository.findAllBySubDonacionIdAndActivoTrue(id, bienesPageable);
		Page<HistorialEstadoDonacion> historial = historialEstadoDonacionesRepository.findAllBySubDonacionIdAndActivoTrue(id, estadosPageable);
		return DonacionMapper.toResponse(subDonacion, bienes, historial, vencimientosPor(List.of(id)));
	}

	@Override
	public DonacionResponse createDonacion(DonacionRequestCreate request, Pageable pageable) {
		Donante donante = getDonante(request.donanteId());
		Donante representante = getRepresentante(donante, request.representanteId());

		Donacion donacion = Donacion.builder()
				.donante(donante)
				.representante(representante)
				.fecha(LocalDate.now())
				.descripcion(request.descripcion())
				.build();

		SubDonacionesGenerator.crearSubDonaciones(
				donacion,
				request.bienes(),
				getUniqueSubCategoriasById(request
						.bienes()
						.stream()
						.map(BienRequestCreate::subCategoriaId)
						.toList()
				)
		);

		List<SubDonacion> subDonaciones = donacion.getSubDonaciones();
		LocalDateTime ahora = LocalDateTime.now();

		subDonaciones.forEach(s -> {
			s.setFechaAlta(ahora);

			s.ingresarAlDeposito(null, "se realizo una donacion", ahora);
		});

		donante.setUltimaDonacionRealizada(ahora.toLocalDate());
		donantesRepository.save(donante);

		if (representante != null) {
			representante.setUltimaDonacionRealizada(ahora.toLocalDate());
			donantesRepository.save(representante);
		}

		donacionesRepository.save(donacion);
		subDonacionesRepository.saveAll(subDonaciones);
		return DonacionMapper.toResponse(
				donacion,
				new PageImpl<>(subDonaciones, pageable, subDonaciones.size())
		);
	}

	@Override
	public DonacionResponse updateDonacion(Long id, DonacionRequestUpdate request, Pageable pageable) {
		Donacion donacion = getDonacion(id);
		Donante donante = getDonante(request.donanteId());
		Donante representante = getRepresentante(donante, request.representanteId());

		donacion.setFechaModificacion(LocalDateTime.now());
		donacion.setDonante(donante);
		donacion.setRepresentante(representante);
		donacion.setDescripcion(request.descripcion());

		donacionesRepository.save(donacion);
		Page<SubDonacion> subDonaciones = subDonacionesRepository.findAllByDonacionIdAndActivoTrue(id, pageable);
		return DonacionMapper.toResponse(donacion, subDonaciones);
	}

	@Override
	public BienResponse updateBien(Long id, BienRequestUpdate request) {
		Bien bien = getBien(id);
		SubDonacion subDonacion = bien.getSubDonacion();

		LocalDateTime ahora = LocalDateTime.now();
		bien.setFechaModificacion(ahora);
		subDonacion.setFechaModificacion(ahora);

		subDonacion.eliminarConteoBien(bien);

		bien.setCantidad(request.cantidad());
		bien.setPesoKg(request.pesoKG());
		bien.setVolumenM3(request.volumenM3());
		bien.setDescripcion(request.descripcion());

		subDonacion.agregarConteoBien(bien);

		subDonacionesRepository.save(subDonacion); // con el cascade lo guarda
		return DonacionMapper.toResponse(bien);
	}

	// transaccional: el cambio de estado y el aviso de recepcion (outbox) se guardan juntos
	@Override
	@Transactional
	public EstadoSubDonacionResponse updateEstadoSubDonacion(
			Long id, EstadoSubDonacionRequest request
	) {
		SubDonacion subDonacion = getSubDonacion(id);

		// mismo estado que ya tiene: es un reintento (ej: logistica no recibio la respuesta).
		// no se duplica el historial ni se vuelve a notificar
		if (subDonacion.estaEn(request.estado()))
			return historialEstadoDonacionesRepository
					.findFirstBySubDonacionIdAndActivoTrueOrderByFechaAltaDesc(id)
					.map(DonacionMapper::toResponse)
					.orElseThrow(() -> new ResourceNotFoundException("la subDonación no tiene historial"));

		Usuario usuario = getUsuario(request.usuarioId());
		LocalDateTime ahora = LocalDateTime.now();

		// si no es una transicion valida tira BusinessException (400) y no se guarda nada
		HistorialEstadoDonacion nuevoEstado = subDonacion.cambiarEstado(
				request.estado(), usuario.getId(), request.razon(), null, ahora);
		subDonacion.setFechaModificacion(ahora);

		// vuelve al deposito sin destino o se vencio: deja de contar para el pedido que tenia
		if (subDonacion.getPedido() != null && liberaElPedido(request.estado())) {
			Pedido pedido = subDonacion.getPedido();
			pedido.eliminarSubDonacion(subDonacion);
			pedido.setFechaModificacion(ahora);
			pedidosRepository.save(pedido);
		}

		historialEstadoDonacionesRepository.save(nuevoEstado);
		subDonacionesRepository.save(subDonacion);

		if (subDonacion.estaEn(EstadoDonacion.Entregado))
			notificacionClient.NotificarRecepcion(subDonacion);

		return DonacionMapper.toResponse(nuevoEstado);
	}

	@Override
	public Map<EstadoDonacion, Set<EstadoDonacion>> findAllTransiciones() {
		Map<EstadoDonacion, Set<EstadoDonacion>> transiciones = new EnumMap<>(EstadoDonacion.class);
		for (EstadoDonacion estado : EstadoDonacion.values())
			transiciones.put(estado, estado.siguientes());
		return transiciones;
	}

	private boolean liberaElPedido(EstadoDonacion nuevo) {
		return nuevo == EstadoDonacion.Deposito || nuevo == EstadoDonacion.Vencido;
	}

	@Override
	public Pagina<EntregaResponse> findAllEntregables(Pageable pageable) {
		Page<SubDonacion> subDonaciones = subDonacionesRepository.findAllByEstadoAsignadoAndActivoTrue(pageable);
		return PaginaMapper.toResponse(subDonaciones, DonacionMapper::toEntregaResponse);
	}

	@Override
	public List<EstadoDonacion> findAllEstadosDonacion() {
		return new ArrayList<EstadoDonacion>(EnumSet.allOf(EstadoDonacion.class));
	}

	/****************************
	 *          UTILS           *
	 ****************************/

	private Donacion getDonacion(Long id) {
		return donacionesRepository.findByIdAndActivoTrue(id).orElseThrow(() -> new ResourceNotFoundException("la donación no existe"));
	}

	private SubDonacion getSubDonacion(Long id) {
		return subDonacionesRepository.findByIdAndActivoTrue(id).orElseThrow(() -> new ResourceNotFoundException("la subDonación no existe"));
	}

	private Bien getBien(Long id) {
		return bienesRepository.findByIdAndActivoTrue(id).orElseThrow(() -> new ResourceNotFoundException("el Bien no existe"));
	}

	private Donante getDonante(Long id) {
		return donantesRepository.findByIdAndActivoTrue(id).orElseThrow(() -> new ResourceNotFoundException("el donante no existe"));
	}

	private Donante getRepresentante(Donante donante, Long id) {
		Optional<Donante> representante = donantesRepository.findByIdAndActivoTrue(id);
		representante.ifPresent(donante::validarRepresentante);
		return representante.orElse(null);
	}

	private Usuario getUsuario(Long id) {
		return UsuarioMapper.toEntity(authClient.getUsuario(id));
	}

	private Map<Long, LocalDate> vencimientosPor(List<Long> ids) {
		if (ids == null || ids.isEmpty()) return Collections.emptyMap();

		Map<Long, LocalDate> vencimientos = new HashMap<>();
		for (Object[] fila : bienesRepository.findMinVencimientoBySubDonacionIds(ids)) {
			if (fila[0] == null || fila[1] == null) continue;
			vencimientos.put((Long) fila[0], (LocalDate) fila[1]);
		}
		return vencimientos;
	}

	private Map<Long, SubCategoria> getUniqueSubCategoriasById(List<Long> ids) {
		Set<Long> idUnicos = new HashSet<>(ids);
		List<SubCategoria> subCategorias = subCategoriaRepository.findAllByIdInAndActivoTrue(new HashSet<>(ids));

		if (idUnicos.size() != subCategorias.size())
			throw new BadRequestException("Hay un Id de subCategoria inválido");

		return subCategorias.stream().collect(Collectors.toMap(SubCategoria::getId, s -> s));
	}
}
