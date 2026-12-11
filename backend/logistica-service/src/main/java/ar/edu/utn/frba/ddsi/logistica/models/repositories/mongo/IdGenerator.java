package ar.edu.utn.frba.ddsi.logistica.models.repositories.mongo;

import com.mongodb.client.MongoClient;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class IdGenerator {
  private final MongoClient mongoClient;
  private final String databaseName;

  public IdGenerator(MongoClient mongoClient, @Value("${spring.data.mongodb.uri}") String uri) {
    this.mongoClient = mongoClient;
    this.databaseName = java.net.URI.create(uri).getPath().replaceFirst("/", "");
  }

  public long nextId(String sequenceName) {
    var collection = mongoClient.getDatabase(databaseName).getCollection("counters");
    Document updated = collection.findOneAndUpdate(
        Filters.eq("_id", sequenceName),
        new Document("$inc", new Document("id", 1L)),
        new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
    );
    return updated.getLong("id");
  }
}
