package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.dto.RankingRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.RankingResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.YearMonth;
import java.util.List;

public interface RankingService {
    RankingResponse rankingActual();
    RankingResponse rankingDelPeriodo(YearMonth periodo);
    List<YearMonth> periodosDisponibles();
    Page<RankingResponse> rankingHistorial(Pageable pageable);
    // guarda el ranking que calculo el workflow de n8n, reemplazando el del mismo mes si ya habia
    RankingResponse guardarRanking(YearMonth periodo, RankingRequest request);
}
