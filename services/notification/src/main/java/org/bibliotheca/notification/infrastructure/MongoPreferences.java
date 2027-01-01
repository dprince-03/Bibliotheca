package org.bibliotheca.notification.infrastructure;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.notification.application.PreferenceStore;
import org.bibliotheca.notification.domain.Preferences;
import org.bibliotheca.notification.domain.QuietHours;
import org.bson.Document;
import org.bson.conversions.Bson;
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
    return d == null ? Preferences.DEFAULT : read(d);
  }

  private static Preferences read(Document d) {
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
  public Preferences change(
      UUID accountId, Boolean push, Boolean email, Optional<QuietHours> quietHours) {
    Preferences first =
        Preferences.DEFAULT; // for what was not given, if the person has no document
    return read(
        preferences.findOneAndUpdate(
            Filters.eq("_id", accountId),
            Updates.combine(
                set("push", push, first.push()),
                set("email", email, first.email()),
                quietHours == null
                    ? Updates.setOnInsert("quiet_hours", null)
                    : Updates.set(
                        "quiet_hours", quietHours.map(MongoPreferences::document).orElse(null))),
            new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)));
  }

  private static Bson set(String field, Boolean given, boolean first) {
    return given == null ? Updates.setOnInsert(field, first) : Updates.set(field, given);
  }

  private static Document document(QuietHours q) {
    return new Document("start", q.start().toString())
        .append("end", q.end().toString())
        .append("time_zone", q.zone().getId());
  }

  @Override
  public void erase(UUID accountId) {
    preferences.deleteOne(Filters.eq("_id", accountId));
  }
}
