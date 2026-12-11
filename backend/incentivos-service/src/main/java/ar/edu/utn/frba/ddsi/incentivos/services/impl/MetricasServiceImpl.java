package ar.edu.utn.frba.ddsi.incentivos.services.impl;

import ar.edu.utn.frba.ddsi.incentivos.dto.DonacionesPorMesResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.MetricasDonanteResponse;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.SubDonacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.metricas.Ranking;
import ar.edu.utn.frba.ddsi.incentivos.models.repositories.DonantesRepository;
import ar.edu.utn.frba.ddsi.incentivos.models.repositories.RankingsRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.MetricasService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.stream.Collectors;

@AllArgsConstructor
@Service
public class MetricasServiceImpl implements MetricasService {
    // meses que se muestran en el grafico de evolucion
    private static final int MESES_EVOLUCION = 6;

    private final DonantesRepository donantesRepository;
    private final RankingsRepository rankingsRepository;

    // las metricas se calculan de las subdonaciones guardadas, no se persisten aparte
    @Override
    @Transactional(readOnly = true)
    public MetricasDonanteResponse buscarMetricas(Long id) {
        Donante d = getOr404(id);
        List<SubDonacion> donaciones = d.getDonaciones();

        Map<YearMonth, Long> porMes = donaciones.stream()
                .filter(s -> s.getFecha() != null)
                .collect(Collectors.groupingBy(s -> YearMonth.from(s.getFecha()), Collectors.counting()));

        YearMonth ahora = YearMonth.now();
        List<DonacionesPorMesResponse> evolucion = new ArrayList<>();
        for (int i = MESES_EVOLUCION - 1; i >= 0; i--) {
            YearMonth mes = ahora.minusMonths(i);
            evolucion.add(new DonacionesPorMesResponse(mes.toString(), porMes.getOrDefault(mes, 0L)));
        }

        long organizaciones = donaciones.stream()
                .map(SubDonacion::getBeneficiarioAsignadoId)
                .filter(Objects::nonNull)
                .distinct()
                .count();

        // posicion en el ultimo ranking generado
        Ranking ultimo = rankingsRepository.findAllByOrderByPeriodoDesc(PageRequest.of(0, 1))
                .stream().findFirst().orElse(null);
        Integer posicion = null;
        if (ultimo != null)
            for (int i = 0; i < ultimo.getTop().size(); i++)
                if (id.equals(ultimo.getTop().get(i).getDonanteId())) {
                    posicion = i + 1;
                    break;
                }

        return new MetricasDonanteResponse(
                donaciones.size(),
                organizaciones,
                porMes.getOrDefault(ahora, 0L),
                porMes.getOrDefault(ahora.minusMonths(1), 0L),
                d.getNombreCategoria(),
                posicion,
                ultimo != null ? ultimo.getPeriodo().toString() : null,
                evolucion
        );
    }

    private Donante getOr404(Long id) {
        return donantesRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Donante no encontrado: " + id));
    }
}
