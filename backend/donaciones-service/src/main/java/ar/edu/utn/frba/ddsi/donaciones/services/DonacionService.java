package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.*;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.DonacionFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.SubDonacionFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;
import java.util.Set;


public interface DonacionService {

    Pagina<DonacionResponse> findAllDonaciones(DonacionFiltro filtro, Pageable pageable);

    Pagina<SubDonacionResponse> findAllSubDonaciones(SubDonacionFiltro filtro, Pageable pageable);

    DonacionResponse findDonacionById(Long id, Pageable pageable);

    SubDonacionResponse findSubDonacionById(Long id, Pageable bienesPageable, Pageable estadosPageable);

    DonacionResponse createDonacion(DonacionRequestCreate request, Pageable pageable);

    DonacionResponse updateDonacion(Long id, DonacionRequestUpdate request, Pageable pageable);

    BienResponse updateBien(Long id, BienRequestUpdate request);

    EstadoSubDonacionResponse updateEstadoSubDonacion(Long id, EstadoSubDonacionRequest request);

    Pagina<EntregaResponse> findAllEntregables(Pageable pageable);

	List<EstadoDonacion> findAllEstadosDonacion();

	// diagrama de estados: a que estados puede pasar cada uno
	Map<EstadoDonacion, Set<EstadoDonacion>> findAllTransiciones();
}
