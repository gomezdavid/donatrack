package ar.edu.utn.frba.ddsi.donaciones.models.entities.importador;

import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.importador.ImportacionFilaDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.handler.DonanteHandler;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import lombok.AllArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante.HUMANO;
import static ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante.JURIDICO;

@Component
@AllArgsConstructor
public class ImportadorCSV implements ImportadorInterface {

    private static final String CARACTERES_CREDENCIAL = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private static final String ESTADO_INVALIDO = "INVALIDO";


    private static final int COL_TIPO_PERSONA = 0;
    private static final int COL_TIPO_DOC = 1;
    private static final int COL_DOCUMENTO = 2;
    private static final int COL_NOMBRE = 3;
    private static final int COL_EMAIL = 4;
    private static final int COL_TELEFONO = 5;

    private final List<DonanteHandler> donanteHandler;

    @Override
    public void procesarDonantes(String pathCsv, int tamano, Consumer<List<Donante>> procesarBatch) throws IOException {
        File file = resolverArchivo(pathCsv);
        try (InputStream in = new FileInputStream(file)) {
            List<Donante> donantes = aDonantes(previsualizar(in));
            for (int i = 0; i < donantes.size(); i += tamano) {
                procesarBatch.accept(new ArrayList<>(donantes.subList(i, Math.min(i + tamano, donantes.size()))));
            }
        }
    }

    @Override
    public List<ImportacionFilaDTO> previsualizar(InputStream in) throws IOException {
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setIgnoreEmptyLines(true)
                     .setTrim(true)
                     .build()
                     .parse(reader)) {

            List<ImportacionFilaDTO> filas = new ArrayList<>();
            int indice = 0;
            for (CSVRecord record : parser) {
                filas.add(aFila(indice++, record));
            }
            return filas;
        }
    }

    private ImportacionFilaDTO aFila(int indice, CSVRecord record) {
        String tipoPersona = campo(record, COL_TIPO_PERSONA);
        String tipoDoc = campo(record, COL_TIPO_DOC);
        String documento = campo(record, COL_DOCUMENTO);
        String nombre = campo(record, COL_NOMBRE);
        String email = campo(record, COL_EMAIL);
        String telefono = campo(record, COL_TELEFONO);

        String estado = esValida(tipoPersona, documento, nombre, email) ? null : ESTADO_INVALIDO;
        return new ImportacionFilaDTO(indice, tipoPersona, tipoDoc, documento, nombre, email, telefono, estado);
    }

    private boolean esValida(String tipoPersona, String documento, String nombre, String email) {
        return tipoDe(tipoPersona) != null
                && documento != null && !documento.isBlank()
                && nombre != null && !nombre.isBlank()
                && email != null && !email.isBlank();
    }

    private TipoDonante tipoDe(String tipoPersona) {
        if (tipoPersona == null) return null;
        if (tipoPersona.trim().equalsIgnoreCase("HUMANA")) return HUMANO;
        if (tipoPersona.trim().equalsIgnoreCase("JURIDICA")) return JURIDICO;
        return null;
    }

    private String campo(CSVRecord record, int index) {
        return index < record.size() ? record.get(index).trim() : "";
    }

    private String generarContrasenaInicial() {
        StringBuilder contrasena = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            contrasena.append(CARACTERES_CREDENCIAL.charAt(RANDOM.nextInt(CARACTERES_CREDENCIAL.length())));
        }
        return contrasena.toString();
    }

    @Override
    public Donante aDonante(ImportacionFilaDTO fila) {
        TipoDonante tipo = tipoDe(fila.tipoPersona());
        if (tipo == null)
            throw new BusinessException("se ingreso un tipo de donante inválido");

        String documento = fila.documento() == null ? "" : fila.documento().trim();
        String nombre = fila.nombreRazonSocial() == null ? "" : fila.nombreRazonSocial().trim();
        String email = fila.email() == null ? "" : fila.email().trim();
        Usuario usuario = Usuario.builder()
                .username(email)
                .contrasena(generarContrasenaInicial())
                .rol(Rol.DONANTE)
                .build();

        DonanteRequestCreate dato = new DonanteRequestCreate(
                nombre.split(" ")[0],
                nombre.split(" ").length > 1 ? nombre.split(" ")[1] : "",
                LocalDate.now(),
                "",
                nombre,
                null,
                null,
                tipo,
                email,
                new DireccionRequest(
                        "Ciudad Autónoma de Buenos Aires",
                        "MOZART",
		                2300L
                ),
                documento,
                null,
                false
        );

        Optional<DonanteHandler> handler = donanteHandler.stream().filter(h -> h.getTipo().equals(tipo)).findFirst();
        if (handler.isEmpty())
            throw new BusinessException("se ingreso un tipo de donante inválido");
        return handler.get().crear(dato, usuario,
                new DireccionDTO("Mozart 2300, C1407 Cdad. Autónoma de Buenos Aires", -34.65839467555875, -58.46834038421422)
                );
    }

    @Override
    public List<Donante> aDonantes(List<ImportacionFilaDTO> filas) {
        return filas.stream()
                .filter(f -> !ESTADO_INVALIDO.equals(f.estado()))
                .map(this::aDonante)
                .toList();
    }

    @Override
    public void actualizarDonante(Donante viejo, Donante nuevo) {
        switch (viejo.getTipoDonante()) {
            case JURIDICO -> viejo.setRazonSocial(nuevo.getRazonSocial());
            case HUMANO -> {
                viejo.setNombre(nuevo.getNombre());
                viejo.setApellido(nuevo.getApellido());
            }
        }
        viejo.setDocumento(nuevo.getDocumento());
    }

    private File resolverArchivo(String pathCsv) {
        File file = new File(pathCsv);
        if (!file.exists())
            file = new File(System.getProperty("user.dir") + "/backend/donaciones-service/src/main/resources/" + pathCsv);
        if (!file.exists())
            file = new File(System.getProperty("user.dir") + "/src/main/resources/" + pathCsv);
        return file;
    }
}
