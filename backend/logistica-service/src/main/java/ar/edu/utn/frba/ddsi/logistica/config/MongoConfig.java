package ar.edu.utn.frba.ddsi.logistica.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import dev.morphia.Datastore;
import dev.morphia.Morphia;
import dev.morphia.config.ManualMorphiaConfig;
import dev.morphia.config.MorphiaConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class MongoConfig {

  @Value("${spring.data.mongodb.uri:mongodb://localhost:27017/logistica}")
  private String uri;

  @Bean
  public MongoClient mongoClient() {
    return MongoClients.create(uri);
  }

  @Bean
  public Datastore datastore(MongoClient mongoClient) {
    String dbName = java.net.URI.create(uri).getPath().replaceFirst("/", "");
    MorphiaConfig config = new ManualMorphiaConfig()
        .database(dbName)
        .packages(List.of("ar.edu.utn.frba.ddsi.logistica.models"));
    return Morphia.createDatastore(mongoClient, config);
  }
}