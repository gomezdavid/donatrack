package ar.edu.utn.frba.ddsi.incentivos.services.impl;

import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.incentivos.dto.RankingEntryResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.RankingRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.RankingResponse;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.metricas.Ranking;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.metricas.RankingEntry;
import ar.edu.utn.frba.ddsi.incentivos.models.repositories.RankingsRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.RankingService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

// el ranking lo calcula el workflow de n8n (cron mensual): le pide a incentivos las misiones
// cumplidas por donante en el mes, ordena, y le devuelve el resultado para que quede guardado.
// aca solo se guarda y se consulta, asi hay un unico ranking oficial
@AllArgsConstructor
@Service
public class RankingServiceImpl implements RankingService {

    private static final Logger log = LoggerFactory.getLogger(RankingServiceImpl.class);
    private static final int MAX_PUESTOS = 50;

    private final RankingsRepository rankingsRepository;

    // el ranking se arma al cierre del mes, asi que el "actual" es el del ultimo mes cerrado:
    // el mes en curso todavia no tiene ranking
    @Override
    public RankingResponse rankingActual() {
        return rankingDelPeriodo(ultimoMesCerrado());
    }

    private static YearMonth ultimoMesCerrado() {
        return YearMonth.now().minusMonths(1);
    }

    @Override
    public RankingResponse rankingDelPeriodo(YearMonth periodo) {
        // si el workflow todavia no corrio para ese mes, el ranking sale vacio
        return rankingsRepository.findByPeriodo(periodo)
                .map(this::toResponse)
                .orElse(new RankingResponse(periodo, List.of()));
    }

    @Override
    public List<YearMonth> periodosDisponibles() {
        // ultimo mes cerrado + los que ya quedaron persistidos, del mas nuevo al mas viejo
        Set<YearMonth> periodos = new TreeSet<>(Comparator.reverseOrder());
        periodos.add(ultimoMesCerrado());
        periodos.addAll(rankingsRepository.findPeriodos());
        return new ArrayList<>(periodos);
    }

    @Override
    public Page<RankingResponse> rankingHistorial(Pageable pageable) {
        return rankingsRepository.findAllByOrderByPeriodoDesc(pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional
    public RankingResponse guardarRanking(YearMonth periodo, RankingRequest request) {
        if (periodo.isAfter(YearMonth.now()))
            throw new BadRequestException("no se puede guardar el ranking de un mes que todavia no empezo: " + periodo);
        if (request == null || request.top() == null)
            throw new BadRequestException("falta la lista top");
        if (request.top().size() > MAX_PUESTOS)
            throw new BadRequestException("el ranking admite hasta " + MAX_PUESTOS + " puestos");

        Set<Long> vistos = new HashSet<>();
        Integer anterior = null;
        for (RankingEntryResponse e : request.top()) {
            if (e == null || e.donanteId() == null)
                throw new BadRequestException("cada puesto necesita el donanteId");
            if (e.misionesCumplidas() == null || e.misionesCumplidas() < 0)
                throw new BadRequestException("misionesCumplidas invalido para el donante " + e.donanteId());
            if (!vistos.add(e.donanteId()))
                throw new BadRequestException("el donante " + e.donanteId() + " aparece mas de una vez");
            // tiene que venir ordenado: el orden de la lista es el puesto
            if (anterior != null && e.misionesCumplidas() > anterior)
                throw new BadRequestException("el ranking tiene que venir ordenado de mayor a menor");
            anterior = e.misionesCumplidas();
        }

        // si ya habia uno para ese periodo se reemplaza: volver a correr el workflow no duplica
        List<Ranking> anteriores = rankingsRepository.findAllByPeriodo(periodo);
        rankingsRepository.deleteAll(anteriores);
        rankingsRepository.flush();

        List<RankingEntry> top = new ArrayList<>();
        Ranking ranking = new Ranking(periodo, top);
        for (RankingEntryResponse e : request.top()) {
            RankingEntry entry = new RankingEntry();
            entry.setRanking(ranking);
            entry.setDonanteId(e.donanteId());
            entry.setNombre(e.nombre() == null || e.nombre().isBlank() ? "Donante " + e.donanteId() : e.nombre().trim());
            entry.setMisionesCumplidas(e.misionesCumplidas());
            top.add(entry);
        }
        rankingsRepository.save(ranking);

        log.info("[Ranking] guardado {} con {} donantes{}", periodo, top.size(),
                anteriores.isEmpty() ? "" : " (reemplaza al anterior)");
        return toResponse(ranking);
    }

    private RankingResponse toResponse(Ranking r) {
        List<RankingEntryResponse> top = r.getTop().stream()
                .map(e -> new RankingEntryResponse(e.getDonanteId(), e.getNombre(), e.getMisionesCumplidas()))
                .toList();
        return new RankingResponse(r.getPeriodo(), top);
    }
}
