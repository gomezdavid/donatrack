package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.importador.ImportacionConfirmResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.importador.ImportacionFilaDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.importador.PathDTO;

import java.io.InputStream;
import java.util.List;

public interface ImportadorService {
    void importarDonantes(PathDTO path);

    List<ImportacionFilaDTO> previsualizar(InputStream in);

    ImportacionConfirmResponse confirmar(List<ImportacionFilaDTO> filas);
}
