package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.incentivos.dto.MisionResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.MisionesDonanteResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.MisionesCompletadasResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.Pagina;
import ar.edu.utn.frba.ddsi.incentivos.dto.ResumenDonanteDTO;

import java.time.YearMonth;
import java.util.List;

public interface MisionService {
    MisionesDonanteResponse obtenerMisiones(Long id);

    MisionResponse misionActual(Long id);

    List<MisionesCompletadasResponse> buscarMisionesCompletadas(Long id);

    // misiones que completo cada donante en el mes, para que n8n arme el ranking
    List<ResumenDonanteDTO> getResumenMensual(YearMonth periodo);

    void chequearRachas();

    // le arma al donante el progreso de todas las misiones (al darlo de alta)
    void asignarMisiones(Donante donante);
}
