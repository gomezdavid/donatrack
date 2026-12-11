package ar.edu.utn.frba.ddsi.incentivos.services.impl;

import ar.edu.utn.frba.ddsi.incentivos.models.repositories.CategoriasRepository;
import ar.edu.utn.frba.ddsi.incentivos.dto.MisionResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.MisionProgresoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.MisionesDonanteResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.MisionesCompletadasResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.Pagina;
import ar.edu.utn.frba.ddsi.incentivos.dto.ResumenDonanteDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.ProgresoCategoria;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.ProgresoMision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.ProgresoRacha;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.DefinicionCategoria;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.DefinicionMision;
import ar.edu.utn.frba.ddsi.incentivos.models.repositories.DonantesRepository;
import ar.edu.utn.frba.ddsi.incentivos.models.repositories.ProgresosMisionRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.MisionService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

@AllArgsConstructor
@Service
public class MisionServiceImpl implements MisionService {

    private final DonantesRepository donantesRepository;
    private final CategoriasRepository categoriasRepository;
    private final ProgresosMisionRepository progresosMisionRepository;

    @Override
    @Transactional
    public MisionesDonanteResponse obtenerMisiones(Long id) {
        Donante donante = getOr404(id);
        List<DefinicionCategoria> categorias = categoriasRepository.findAllByOrderByIdAsc();
        inicializarProgresosFaltantes(donante, categorias);

        Map<Long, ProgresoMision> progresoPorMision = new HashMap<>();
        for (ProgresoMision progreso : donante.getProgresos()) {
            if (progreso.getDefinicion() != null && progreso.getDefinicion().getId() != null)
                progresoPorMision.putIfAbsent(progreso.getDefinicion().getId(), progreso);
        }

        List<MisionProgresoResponse> misiones = new ArrayList<>();
        boolean anterioresCompletas = true;
        for (DefinicionCategoria categoria : categorias) {
            List<DefinicionMision> definiciones = categoria.getMisiones().stream()
                    .sorted(Comparator.comparing(DefinicionMision::getId))
                    .toList();
            for (DefinicionMision definicion : definiciones) {
                ProgresoMision progreso = progresoPorMision.get(definicion.getId());
                if (progreso == null) continue;

                boolean completada = progreso.estaCompletada();
                String estado = completada ? "completed"
                        : anterioresCompletas ? "disponible" : "locked";
                int actual = progreso.progresoActual();
                int total = progreso.progresoTotal();
                misiones.add(new MisionProgresoResponse(
                        definicion.getId(), categoria.getNombre(), definicion.getNombre(),
                        definicion.getDescripcion(), actual, total, Math.max(total - actual, 0), estado));
                if (!completada) anterioresCompletas = false;
            }
        }

        int indiceCategoria = donante.getCategoriaActualIdx() == null ? 0 : donante.getCategoriaActualIdx();
        if (categorias.isEmpty()) return new MisionesDonanteResponse("Sin categoría", misiones);
        indiceCategoria = Math.max(0, Math.min(indiceCategoria, categorias.size() - 1));
        return new MisionesDonanteResponse(categorias.get(indiceCategoria).getNombre(), misiones);
    }

    private void inicializarProgresosFaltantes(Donante donante, List<DefinicionCategoria> categorias) {
        Set<Long> definicionesExistentes = new HashSet<>();
        donante.getProgresos().stream()
                .map(ProgresoMision::getDefinicion)
                .filter(definicion -> definicion != null && definicion.getId() != null)
                .forEach(definicion -> definicionesExistentes.add(definicion.getId()));

        boolean agregado = false;
        for (DefinicionCategoria categoria : categorias) {
            for (DefinicionMision definicion : categoria.getMisiones().stream()
                    .sorted(Comparator.comparing(DefinicionMision::getId)).toList()) {
                if (definicionesExistentes.add(definicion.getId())) {
                    ProgresoMision progreso = definicion.crearProgreso();
                    progreso.setDonante(donante);
                    donante.getProgresos().add(progreso);
                    agregado = true;
                }
            }
        }
        if (agregado) donantesRepository.save(donante);
    }

    @Override
    public List<MisionesCompletadasResponse> buscarMisionesCompletadas(Long id) {
        Donante d = getOr404(id);
        return d.misionesCompletadas().stream()
                .map(m -> new MisionesCompletadasResponse(m.getDefinicion().getNombre()))
                .toList();
    }

    @Override
    public MisionResponse misionActual(Long id) {
        Donante d = getOr404(id);
        ProgresoMision m = d.getMisionActual();
        if (m == null) return new MisionResponse("Ninguna", "Completaste todo el camino", 0, 0, true);
        return new MisionResponse(
                m.getDefinicion().getNombre(),
                m.getDefinicion().getDescripcion(),
                m.progresoActual(),
                m.progresoTotal(),
                m.estaCompletada()
        );
    }

    private Donante getOr404(Long id) {
        return donantesRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Donante no encontrado: " + id));
    }

    // datos para el ranking mensual que arma n8n: solo los donantes que completaron alguna mision
    // en ese mes (no las de toda la historia), de mas a menos
    @Override
    public List<ResumenDonanteDTO> getResumenMensual(YearMonth periodo) {
        List<ProgresosMisionRepository.MisionesPorDonante> conteo = progresosMisionRepository.contarCompletadasEntre(
                periodo.atDay(1).atStartOfDay(),
                periodo.plusMonths(1).atDay(1).atStartOfDay()
        );
        if (conteo.isEmpty()) return List.of();

        Map<Long, Donante> donantes = new HashMap<>();
        donantesRepository.findAllById(conteo.stream().map(ProgresosMisionRepository.MisionesPorDonante::getDonanteId).toList())
                .forEach(d -> donantes.put(d.getId(), d));

        return conteo.stream()
                .map(c -> {
                    Donante d = donantes.get(c.getDonanteId());
                    String nombre = d != null ? d.getNombreCompleto().trim() : "";
                    return new ResumenDonanteDTO(
                            c.getDonanteId(),
                            nombre.isEmpty() ? "Donante " + c.getDonanteId() : nombre,
                            c.getCantidad().intValue());
                })
                .sorted(Comparator.comparingInt(ResumenDonanteDTO::misionesCompletadas).reversed()
                        .thenComparing(ResumenDonanteDTO::donanteId))
                .toList();
    }

    @Override
    @Transactional
    public void chequearRachas() {
        donantesRepository.findAll().stream()
                .flatMap(d -> d.getProgresos().stream())
                .filter(ProgresoRacha.class::isInstance)
                .map(ProgresoRacha.class::cast)
                .forEach(ProgresoRacha::chequearVigencia);

        System.out.println("[Rachas] revision mensual ejecutada");
    }

    @Override
    public void asignarMisiones(Donante donante) {
        donante.inicializarMisiones(categoriasRepository.findAllByOrderByIdAsc());
    }
}
