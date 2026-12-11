package ar.edu.utn.frba.ddsi.logistica.api;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.mongodb.MongoDBContainer;

// los tests de la api guardan en un mongo de verdad: testcontainers levanta uno en docker con la
// misma imagen que el compose y lo comparten todos los tests (se borra solo al terminar). Asi no
// hace falta tener el compose levantado ni se escribe en el mongo de desarrollo. Solo pide docker
public final class MongoDePrueba {
    private static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7");

    private MongoDePrueba() {}

    // se usa desde un @DynamicPropertySource de cada test que toca mongo
    public static synchronized void configurar(DynamicPropertyRegistry registry) {
        if (!MONGO.isRunning())
            MONGO.start();
        registry.add("spring.data.mongodb.uri", () -> MONGO.getConnectionString() + "/logistica_test");
    }
}
