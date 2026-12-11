package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.donaciones.dto.importador.ImportacionConfirmResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.importador.ImportacionFilaDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.importador.PathDTO;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.importador.DonanteBatchProcessor;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.importador.ImportadorInterface;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.DonantesRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.ImportadorService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@AllArgsConstructor
@Service
public class ImportadorServiceImpl implements ImportadorService {
    private final ImportadorInterface importador;
    private final DonanteBatchProcessor batchProcessor;
    private final DonantesRepository donantesRepository;

    private static final int tamano = 7;
    private static final int TAMANO_CONSULTA_MAILS = 1000;
    private static final String ESTADO_INVALIDO = "INVALIDO";
    private static final String ESTADO_EXISTENTE = "EXISTENTE";
    private static final String ESTADO_NUEVO = "NUEVO";

    @Override
    public void importarDonantes(PathDTO path) {
        try {
            importador.procesarDonantes(path.path(), tamano, batchProcessor::procesarBatch);
        } catch (IOException e) {
            throw new BusinessException("No se pudo leer el archivo: " + e.getMessage());
        }
    }

    @Override
    public List<ImportacionFilaDTO> previsualizar(InputStream in) {
        try {
            List<ImportacionFilaDTO> filas = importador.previsualizar(in);
            Set<String> existentes = mailsExistentes(filas);
            return filas.stream()
                    .map(fila -> marcarEstado(fila, existentes))
                    .toList();
        } catch (IOException e) {
            throw new BusinessException("No se pudo leer el archivo: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public ImportacionConfirmResponse confirmar(List<ImportacionFilaDTO> filas) {
        if (filas == null || filas.isEmpty())
            throw new BusinessException("no hay filas para importar");

        List<ImportacionFilaDTO> validas = filas.stream()
                .filter(f -> !ESTADO_INVALIDO.equals(f.estado()))
                .toList();

        if (validas.isEmpty())
            throw new BusinessException("todas las filas seleccionadas son inválidas");

        List<Donante> donantes = importador.aDonantes(validas);
        return batchProcessor.procesarBatch(donantes);
    }

    private Set<String> mailsExistentes(List<ImportacionFilaDTO> filas) {
        List<String> mails = filas.stream()
                .filter(f -> !ESTADO_INVALIDO.equals(f.estado()))
                .map(ImportacionFilaDTO::email)
                .filter(email -> email != null && !email.isBlank())
                .distinct()
                .toList();

        if (mails.isEmpty())
            return Set.of();

        // se consulta de a lotes: con un csv de 20k filas un solo IN tendria 20k parametros
        Set<String> existentes = new HashSet<>();
        for (int i = 0; i < mails.size(); i += TAMANO_CONSULTA_MAILS) {
            List<String> lote = mails.subList(i, Math.min(i + TAMANO_CONSULTA_MAILS, mails.size()));
            existentes.addAll(donantesRepository.findMailsByMailIn(lote));
        }
        return existentes;
    }

    private ImportacionFilaDTO marcarEstado(ImportacionFilaDTO fila, Set<String> existentes) {
        if (ESTADO_INVALIDO.equals(fila.estado()))
            return fila;
        String estado = existentes.contains(fila.email()) ? ESTADO_EXISTENTE : ESTADO_NUEVO;
        return new ImportacionFilaDTO(
                fila.indice(), fila.tipoPersona(), fila.tipoDoc(), fila.documento(),
                fila.nombreRazonSocial(), fila.email(), fila.telefono(), estado);
    }
}
