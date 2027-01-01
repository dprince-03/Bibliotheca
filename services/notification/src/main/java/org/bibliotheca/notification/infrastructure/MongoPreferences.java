package org.bibliotheca.notification.infrastructure;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;
import org.bibliotheca.notification.application.PreferenceStore;
import org.bibliotheca.notification.domain.Preferences;
import org.bibliotheca.notification.domain.QuietHours;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

/** The {@code preferences} collection: one document per person, with the account ID as its ID. */
@Component
class MongoPreferences implements PreferenceStore {

  private final MongoCollection<Document> preferences;

  MongoPreferences(MongoTemplate mongo) {
    preferences = mongo.getCollection("preferences");
  }

  @Override
  public Preferences of(UUID accountId) {
    Document d = preferences.find(Filters.eq("_id", accountId)).first();
    if (d == null) {
      return Preferences.DEFAULT;
    }
    Document q = d.get("quiet_hours", Document.class);
    return new Preferences(
        d.getBoolean("push"),
        d.getBoolean("email"),
        q == null
            ? null
            : new QuietHours(
                LocalTime.parse(q.getString("start")),
                LocalTime.parse(q.getString("end")),
                ZoneId.of(q.getString("time_zone"))));
  }

  @Override
  public void save(UUID accountId, Preferences p) {
    QuietHours q = p.quietHours();
    preferences.replaceOne(
        Filters.eq("_id", accountId),
        new Document("_id", accountId)
            .append("push", p.push())
            .append("email", p.email())
            .append(
                "quiet_hours",
                q == null
                    ? null
                    : new Document("start", q.start().toString())
                        .append("end", q.end().toString())
                        .append("time_zone", q.zone().getId())),
        new ReplaceOptions().upsert(true));
  }

  @Override
  public void erase(UUID accountId) {
    preferences.deleteOne(Filters.eq("_id", accountId));
  }
}
