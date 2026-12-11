package ar.edu.utn.frba.ddsi.logistica.models.repositories.mongo;

import ar.edu.utn.frba.ddsi.logistica.dto.graphql.EntregaGraphQLFilter;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.RutaGraphQLFilter;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoRuta;
import com.mongodb.DBRef;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import dev.morphia.Datastore;
import dev.morphia.Morphia;
import dev.morphia.config.ManualMorphiaConfig;
import org.bson.Document;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// revisa el filtro que arma morphia para las consultas graphql, sin levantar mongo:
// toDocument() solo traduce, no va al servidor
class MongoConsultasGraphQLRepositoryTest {

    private static MongoClient cliente;
    private static Datastore datastore;
    private static MongoConsultasGraphQLRepository repositorio;

    @BeforeAll
    static void armarDatastore() {
        cliente = MongoClients.create("mongodb://localhost:27017");
        datastore = Morphia.createDatastore(cliente, new ManualMorphiaConfig()
                .database("logistica_test")
                .packages(List.of("ar.edu.utn.frba.ddsi.logistica.models")));
        repositorio = new MongoConsultasGraphQLRepository(datastore);
    }

    @AfterAll
    static void cerrar() {
        cliente.close();
    }

    @Test
    void filtroDeEntregasPorEstadosCamionFechasYTexto() {
        EntregaGraphQLFilter filtro = new EntregaGraphQLFilter(
                null, null, List.of(EstadoEntrega.PENDIENTE, EstadoEntrega.ASIGNADA),
                null, 15L, 3L,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), "mozart");

        String consulta = comoJson(repositorio.queryEntregas(filtro).toDocument());

        assertTrue(consulta.contains("\"activo\": true"), consulta);
        assertTrue(consulta.contains("\"estado\": {\"$in\": [\"PENDIENTE\", \"ASIGNADA\"]}"), consulta);
        assertTrue(consulta.contains("\"beneficiarioId\": 15"), consulta);
        // la referencia se compara igual que como la guarda morphia (DBRef con solo el id)
        assertTrue(consulta.contains("\"camionResponsable\": {\"$ref\": \"camiones\", \"$id\": 3}"), consulta);
        // el rango va en un $and para que el $lte no pise al $gte, y como fecha (no como texto)
        assertTrue(consulta.contains("\"$and\""), consulta);
        assertTrue(consulta.contains("\"fechaAlta\": {\"$gte\": {\"$date\""), consulta);
        assertTrue(consulta.contains("\"fechaAlta\": {\"$lte\": {\"$date\""), consulta);
        assertTrue(consulta.contains("\"direccion\": {\"$regex\""), consulta);
        assertTrue(consulta.contains("\"deliveryCode\": {\"$regex\""), consulta);
        // sin distinguir mayusculas
        assertTrue(consulta.contains("\"options\": \"i\"") || consulta.contains("\"$options\": \"i\""), consulta);
    }

    @Test
    void filtroDeRutasPorCamionEstadoYEntrega() {
        RutaGraphQLFilter filtro = new RutaGraphQLFilter(
                null, EstadoRuta.EN_CURSO, null, 4L, null, 99L, null, null);

        String consulta = comoJson(repositorio.queryRutas(filtro).toDocument());

        assertTrue(consulta.contains("\"estado\": \"EN_CURSO\""), consulta);
        assertTrue(consulta.contains("\"camion\": {\"$ref\": \"camiones\", \"$id\": 4}"), consulta);
        assertTrue(consulta.contains("\"destinos.entrega\": {\"$ref\": \"entregas\", \"$id\": 99}"), consulta);
    }

    // con los codecs de morphia: el documento trae las fechas como LocalDateTime
    private static String comoJson(Document consulta) {
        return consulta.toJson(datastore.getCodecRegistry().get(Document.class));
    }

    @Test
    void elIdDeUnaReferenciaSeLeeSeaDBRefODocumento() {
        assertEquals(5L, MongoConsultasGraphQLRepository.idDeReferencia(new DBRef("camiones", 5L)));
        assertEquals(6L, MongoConsultasGraphQLRepository.idDeReferencia(new Document("$ref", "camiones").append("$id", 6L)));
        assertEquals(7L, MongoConsultasGraphQLRepository.idDeReferencia(7L));
        assertEquals(null, MongoConsultasGraphQLRepository.idDeReferencia(null));
    }
}
