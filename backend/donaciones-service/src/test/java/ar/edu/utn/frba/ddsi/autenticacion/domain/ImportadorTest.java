package ar.edu.utn.frba.ddsi.autenticacion.domain;


import ar.edu.utn.frba.ddsi.donaciones.dto.importador.ImportacionFilaDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.importador.ImportadorCSV;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Contacto;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.handler.HumanoHandler;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.handler.JuridicoHandler;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ImportadorTest {
    private final ImportadorCSV importadorCSV = new ImportadorCSV(List.of(new HumanoHandler(), new JuridicoHandler()));


    @Test
    void importarDonantesCSV(){
        List<Donante> donantes = new ArrayList<>();

        try {
            String path = "src/test/java/ar/edu/utn/frba/ddsi/donaciones/ListaDonantes.csv";
            if (!new File(path).exists()) {
                path = "backend/donaciones-service/" + path;
            }
            importadorCSV.procesarDonantes(path, 10, donantes::addAll);
        }
        catch(IOException e) {
            fail("El test fallo por excepcion en procesarDonantes: " + e.getMessage());
        }

        assertFalse(donantes.isEmpty());
    }

    @Test
    void cambiarDatosDonanteCSV(){

        Donante viejo = Donante
                .builder()
                .nombre("nombre1")
                .apellido("apellido1")
                .documento("123456789")
                .tipoDonante(TipoDonante.HUMANO)
                .build();

        Donante nuevo = Donante
                .builder()
                .nombre("nombre2")
                .apellido("apellido2")
                .documento("987654321")
                .tipoDonante(TipoDonante.HUMANO)
                .build();


        importadorCSV.actualizarDonante(viejo, nuevo);

        assertEquals("nombre2", viejo.getNombre());
        assertEquals("apellido2", viejo.getApellido());
        assertEquals("987654321", viejo.getDocumento());
    }

    @Test
    void previsualizarParseaCamposEntrecomilladosConComas() throws IOException {
        String csv = "TipoPersona,TipoDoc,Documento,\"Nombre/Razón Social\",Email,Teléfono\n"
                + "JURIDICA,CUIT,30-12345678-9,\"Construcciones, S.A.\",contacto@empresa.com,+54 11 5555-5555\n";

        List<ImportacionFilaDTO> filas = importadorCSV.previsualizar(
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));

        assertEquals(1, filas.size());
        ImportacionFilaDTO fila = filas.getFirst();
        assertEquals(0, fila.indice());
        assertEquals("JURIDICA", fila.tipoPersona());
        assertEquals("CUIT", fila.tipoDoc());
        assertEquals("30-12345678-9", fila.documento());
        assertEquals("Construcciones, S.A.", fila.nombreRazonSocial());
        assertEquals("contacto@empresa.com", fila.email());
        assertEquals("+54 11 5555-5555", fila.telefono());
        assertNull(fila.estado());
    }

    @Test
    void previsualizarMarcaFilasInvalidas() throws IOException {
        String csv = "TipoPersona,TipoDoc,Documento,\"Nombre/Razón Social\",Email,Teléfono\n"
                + "OTRO,DNI,,,\n"
                + "HUMANA,DNI,28456905,Ana Navarro,ana@mail.com,+54 11 5181-9600\n";

        List<ImportacionFilaDTO> filas = importadorCSV.previsualizar(
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));

        assertEquals(2, filas.size());
        assertEquals("INVALIDO", filas.get(0).estado());
        assertNull(filas.get(1).estado());
        assertEquals("Ana Navarro", filas.get(1).nombreRazonSocial());
    }

    @Test
    void aDonanteMapeaHumanoYJuridico() {
        ImportacionFilaDTO humano = new ImportacionFilaDTO(
                0, "HUMANA", "DNI", "28456905", "Ana Navarro", "ana@mail.com", "+54 11 5181-9600", "NUEVO");
        Donante donHumano = importadorCSV.aDonante(humano);
        assertEquals(TipoDonante.HUMANO, donHumano.getTipoDonante());
        assertEquals("28456905", donHumano.getDocumento());
        assertEquals("ana@mail.com", donHumano.getMail());

        ImportacionFilaDTO juridico = new ImportacionFilaDTO(
                1, "JURIDICA", "CUIT", "30-12345678-9", "Construcciones, S.A.", "c@empresa.com", "", "NUEVO");
        Donante donJuridico = importadorCSV.aDonante(juridico);
        assertEquals(TipoDonante.JURIDICO, donJuridico.getTipoDonante());
        assertEquals("Construcciones, S.A.", donJuridico.getRazonSocial());
    }
}
