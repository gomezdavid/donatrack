package ar.edu.utn.frba.ddsi.incentivos.config;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.FactoryCategorias;
import ar.edu.utn.frba.ddsi.incentivos.models.repositories.CategoriasRepository;
import ar.edu.utn.frba.ddsi.incentivos.models.repositories.DonantesRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.MisionService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// las categorias y misiones estaban definidas en FactoryCategorias pero nunca se
// guardaban, y a los donantes no se les armaba el progreso: la seccion de incentivos
// siempre decia "Ninguna". Al arrancar guardamos las definiciones si no estan y le
// armamos el progreso a los donantes que no lo tengan
@Component
@RequiredArgsConstructor
public class SeederMisiones implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SeederMisiones.class);

    private final CategoriasRepository categoriasRepository;
    private final DonantesRepository donantesRepository;
    private final MisionService misionService;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (categoriasRepository.count() == 0) {
            categoriasRepository.saveAll(FactoryCategorias.getDefiniciones());
            log.info("[SeederMisiones] cargue las categorias y misiones");
        }

        List<Donante> sinMisiones = donantesRepository.findAll().stream()
                .filter(d -> d.getProgresos().isEmpty())
                .toList();
        sinMisiones.forEach(misionService::asignarMisiones);
        donantesRepository.saveAll(sinMisiones);
        if (!sinMisiones.isEmpty())
            log.info("[SeederMisiones] arme el progreso de {} donantes", sinMisiones.size());
    }
}
