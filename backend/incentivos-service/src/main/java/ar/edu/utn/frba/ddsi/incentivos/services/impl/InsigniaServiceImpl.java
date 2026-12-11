package ar.edu.utn.frba.ddsi.incentivos.services.impl;

import ar.edu.utn.frba.ddsi.incentivos.dto.DestacadosResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.DonanteDestacadoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.InsigniaPublicaResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.InsigniasResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.PerfilPublicoResponse;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.metricas.Ranking;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.metricas.RankingEntry;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.repositories.DonantesRepository;
import ar.edu.utn.frba.ddsi.incentivos.models.repositories.RankingsRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.InsigniaService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@AllArgsConstructor
@Service
public class InsigniaServiceImpl implements InsigniaService {

    // la consigna pide destacar a los tres primeros del ranking mensual
    private static final int DESTACADOS = 3;
    private static final Comparator<Insignia> POR_ID =
            Comparator.comparing(Insignia::getId, Comparator.nullsLast(Comparator.naturalOrder()));

    private final DonantesRepository donantesRepository;
    private final RankingsRepository rankingsRepository;

    @Override
    @Transactional(readOnly = true)
    public List<InsigniasResponse> buscarInsignias(Long id) {
        Donante d = getOr404(id);
        return d.getInsignias().stream()
                .sorted(POR_ID)
                .map(i -> toResponse(d, i))
                .toList();
    }

    @Override
    @Transactional
    public InsigniasResponse cambiarVisibilidad(Long donanteId, Long insigniaId, boolean visible) {
        Donante d = getOr404(donanteId);
        Insignia insignia = d.getInsignia(insigniaId)
                .orElseThrow(() -> new NoSuchElementException("El donante " + donanteId + " no tiene la insignia " + insigniaId));
        insignia.setVisible(visible);
        donantesRepository.save(d);
        return toResponse(d, insignia);
    }

    @Override
    @Transactional(readOnly = true)
    public PerfilPublicoResponse perfilPublico(Long donanteId) {
        Donante d = getOr404(donanteId);
        return new PerfilPublicoResponse(d.getId(), d.getNombrePublico(), d.getNombreCategoria(), insigniasVisibles(d));
    }

    @Override
    @Transactional(readOnly = true)
    public DestacadosResponse destacados() {
        Optional<Ranking> ultimo = rankingsRepository.findAllByOrderByPeriodoDesc(PageRequest.of(0, 1))
                .stream().findFirst();
        if (ultimo.isEmpty()) return new DestacadosResponse(null, List.of());

        List<DonanteDestacadoResponse> top = new ArrayList<>();
        List<RankingEntry> entradas = ultimo.get().getTop();
        for (int i = 0; i < entradas.size() && top.size() < DESTACADOS; i++) {
            RankingEntry e = entradas.get(i);
            Optional<Donante> donante = donantesRepository.findById(e.getDonanteId());
            top.add(new DonanteDestacadoResponse(
                    i + 1,
                    e.getDonanteId(),
                    donante.map(Donante::getNombrePublico).orElse("Donante " + e.getDonanteId()),
                    donante.map(Donante::getNombreCategoria).orElse(null),
                    e.getMisionesCumplidas(),
                    donante.map(this::insigniasVisibles).orElse(List.of())
            ));
        }
        return new DestacadosResponse(ultimo.get().getPeriodo(), top);
    }

    private List<InsigniaPublicaResponse> insigniasVisibles(Donante d) {
        return d.getInsignias().stream()
                .filter(Insignia::esVisible)
                .sorted(POR_ID)
                .map(i -> new InsigniaPublicaResponse(i.getNombre(), i.getDescripcionMision(), d.categoriaDe(i), i.getFechaObtenida()))
                .toList();
    }

    private InsigniasResponse toResponse(Donante d, Insignia i) {
        return new InsigniasResponse(i.getId(), i.getNombre(), i.getDescripcionMision(), d.categoriaDe(i),
                i.getFechaObtenida(), i.esVisible());
    }

    private Donante getOr404(Long id) {
        return donantesRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Donante no encontrado: " + id));
    }

}
