package ar.edu.utn.frba.ddsi.donaciones.models.entities.importador;

import ar.edu.utn.frba.ddsi.donaciones.dto.importador.ImportacionFilaDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.function.Consumer;

public interface ImportadorInterface {
    // Consumer es una funcion que devuelve void y el tipo es el parámetro que acepta
    void procesarDonantes(String path, int tamañoBatch, Consumer<List<Donante>> procesarBatch) throws IOException;

    List<ImportacionFilaDTO> previsualizar(InputStream in) throws IOException;

    Donante aDonante(ImportacionFilaDTO fila);

    List<Donante> aDonantes(List<ImportacionFilaDTO> filas);

    void actualizarDonante(Donante viejo, Donante nuevo);
}
