package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.RankingResponse;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.AlgoritmoAsignacionInterface;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.PaginaMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.RankingMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.BeneficiariosRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.asignacion.CoincidenciasRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.necesidad.NecesidadesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.asignacion.RankingRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.SubDonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.AsignacionesService;
import ar.edu.utn.frba.ddsi.donaciones.services.ParametrosMatchmakingService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.stream.Collectors;

@AllArgsConstructor
@Service
public class AsignacionesServiceImpl implements AsignacionesService {

    private final List<AlgoritmoAsignacionInterface> algoritmos;

    RankingRepository       rankingRepository;
    CoincidenciasRepository coincidenciasRepository;
    NecesidadesRepository   necesidadesRepository;
    BeneficiariosRepository beneficiariosRepository;
    SubDonacionesRepository subDonacionesRepository;
    ParametrosMatchmakingService parametrosService;


    @Override
    public Pagina<RankingResponse> findAll(Pageable pageable) {
        Page<Ranking> rankings = rankingRepository.findAllBySubDonacion_EstadoAndActivoTrue(EstadoDonacion.Deposito, pageable);
        return PaginaMapper.toResponse(rankings, RankingMapper::toResponse);
    }

    @Override
    public List<TipoAlgoritmo> getAlgoritmos() {
        return algoritmos.stream().map(AlgoritmoAsignacionInterface::getTipoAlgoritmo).toList();
    }

    @Override
    public RankingResponse findBySubDonacionId(Long donacionId, Pageable pageable) {
        Ranking ranking = getRanking(donacionId);
        List<Coincidencia> coincidencias = ranking.getCoincidencias();
        return RankingMapper.toResponse(ranking, PaginaMapper.toResponse(coincidencias, pageable));
    }

    @Override
    @Transactional
    public RankingResponse realizarMatchmakingEspecifico(Long id, Pageable pageable) {
        SubDonacion subDonacion = getSubDonacion(id);
        Long subCatId = subDonacion.getSubCategoria().getId();

        Ranking ranking = Ranking.newRanking(
                subDonacion,
                algoritmos.stream().map(AlgoritmoAsignacionInterface::getTipoAlgoritmo).toList()
        );

        ParametrosMatchmaking parametros = parametrosService.vigentes();
        Pageable batch = PageRequest.of(0, 30);
        Page<Necesidad> necesidadesPage;

        do {
            necesidadesPage = necesidadesRepository.findEnProcesoPorSubCategoriaAndEstado(
                    EstadoNecesidad.enProceso, Set.of(subCatId), batch);
            actualizarRanking(ranking, necesidadesPage.stream().toList(), parametros);
            batch = necesidadesPage.nextPageable();
        } while(necesidadesPage.hasNext());

        List<Coincidencia> coincidencias = ranking.getCoincidencias();

        rankingRepository.desactivarPorSubDonacionIds(Set.of(id));
        rankingRepository.save(ranking);
        coincidenciasRepository.saveAll(coincidencias);
        return RankingMapper.toResponse(ranking, PaginaMapper.toResponse(coincidencias, pageable));
    }

    public void actualizarDonacionesTrimestrales() {
        Pageable pageable = PageRequest.of(0, 100);
        Page<Beneficiario> page;
        do {
            page = beneficiariosRepository.findAllByActivoTrue(pageable);
            page.getContent().forEach(b -> {
                b.setCantAnterior(b.getCantActual());
                b.setCantActual(0L);
                beneficiariosRepository.save(b);
            });
            pageable = page.nextPageable();
        } while (page.hasNext());
    }

    @Transactional
    public void realizarMatchmaking() {
        List<TipoAlgoritmo> tiposAlgoritmo = algoritmos.stream().map(AlgoritmoAsignacionInterface::getTipoAlgoritmo).toList();
        // se leen una vez: toda la corrida usa los mismos pesos aunque el admin los cambie en el medio
        ParametrosMatchmaking parametros = parametrosService.vigentes();

        Pageable donacionesPageable = PageRequest.of(0, 100, Sort.by("id"));
        Page<SubDonacion> subDonacionPage;
        do {
            subDonacionPage = subDonacionesRepository.findAllByEstadoAndActivoTrue(
                    EstadoDonacion.Deposito, donacionesPageable);

            Set<Long> subcategoriaIds = subDonacionPage
                    .get()
                    .map(s -> s.getSubCategoria().getId())
                    .collect(Collectors.toSet());

            List<Ranking> rankings = subDonacionPage.get().map(s -> Ranking.newRanking(s, tiposAlgoritmo)).toList();
            Pageable necesidadesPageable = PageRequest.of(0, 100, Sort.by("id"));
            Page<Necesidad> necesidadPage;

            do {
                necesidadPage = necesidadesRepository.findEnProcesoPorSubCategoriaAndEstado(
                        EstadoNecesidad.enProceso, subcategoriaIds, necesidadesPageable
                );
                List<Necesidad> necesidadList = necesidadPage.stream().toList();
                rankings.forEach(ranking -> actualizarRanking(ranking, necesidadList, parametros));
                necesidadesPageable = necesidadPage.nextPageable();
            } while (necesidadPage.hasNext());

            Set<Long> subDonacionIds = subDonacionPage.get()
                    .map(SubDonacion::getId)
                    .collect(Collectors.toSet());

            rankingRepository.desactivarPorSubDonacionIds(subDonacionIds);
            rankingRepository.saveAll(rankings);
            coincidenciasRepository.saveAll(rankings.stream().flatMap(r -> r.getCoincidencias().stream()).toList());

            donacionesPageable = subDonacionPage.nextPageable();
        } while (subDonacionPage.hasNext());
    }

    private SubDonacion getSubDonacion(Long id) {
        return subDonacionesRepository.findByIdAndActivoTrue(id).orElseThrow(()->new BusinessException("La subDonacion no existe"));
    }

    private Ranking getRanking(Long id) {
        return  rankingRepository.findFirstBySubDonacionIdAndActivoTrueOrderByFechaAltaDesc(id).orElseThrow(()-> new BusinessException("no se genero un ranking para esa subdonacion"));
    }

    public void actualizarRanking(Ranking ranking, List<Necesidad> necesidades, ParametrosMatchmaking parametros) {
        algoritmos.forEach(algoritmo -> {
            List<Puntaje> puntajes = algoritmo.filtrarNecesidades(ranking.getSubDonacion(), necesidades, parametros);
            ranking.actualizarCoincidencia(algoritmo.getTipoAlgoritmo(), puntajes);
        });
    }
}
