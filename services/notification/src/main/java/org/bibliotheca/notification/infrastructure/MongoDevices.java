package org.bibliotheca.notification.infrastructure;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.bibliotheca.notification.application.Devices;
import org.bibliotheca.notification.domain.Device;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

/** The {@code devices} collection. */
@Component
class MongoDevices implements Devices {

  /** Proposed 2027-01-01: the app registers each time it starts, so an older one is abandoned. */
  private static final Duration KEPT = Duration.ofDays(270);

  private final MongoCollection<Document> devices;

  MongoDevices(MongoTemplate mongo) {
    devices = mongo.getCollection("devices");
    devices.createIndex(Indexes.ascending("account_id"));
    devices.createIndex(Indexes.ascending("push_token"));
    devices.createIndex(
        Indexes.ascending("seen_at"),
        new IndexOptions().expireAfter(KEPT.toSeconds(), TimeUnit.SECONDS));
  }

  @Override
  public void register(Device d) {
    devices.replaceOne(
        Filters.eq("_id", d.id()),
        new Document("_id", d.id())
            .append("account_id", d.accountId())
            .append("platform", d.platform().name())
            .append("push_token", d.pushToken())
            .append("seen_at", Date.from(d.seenAt())),
        new ReplaceOptions().upsert(true));
    // A reinstalled app has a new ID but may keep its token: one token, one device.
    devices.deleteMany(
        Filters.and(Filters.eq("push_token", d.pushToken()), Filters.ne("_id", d.id())));
    List<UUID> tooMany =
        devices
            .find(Filters.eq("account_id", d.accountId()))
            .sort(Sorts.descending("seen_at", "_id"))
            .skip(MAX)
            .map(old -> old.get("_id", UUID.class))
            .into(new ArrayList<>());
    if (!tooMany.isEmpty()) {
      devices.deleteMany(Filters.in("_id", tooMany));
    }
  }

  @Override
  public List<Device> of(UUID accountId) {
    return devices
        .find(Filters.eq("account_id", accountId))
        .sort(Sorts.descending("seen_at"))
        .map(d ->
            new Device(
                d.get("_id", UUID.class),
                d.get("account_id", UUID.class),
                Device.Platform.valueOf(d.getString("platform")),
                d.getString("push_token"),
                d.getDate("seen_at").toInstant()))
        .into(new ArrayList<>());
  }

  @Override
  public boolean remove(UUID accountId, UUID deviceId) {
    return devices
            .deleteOne(
                Filters.and(Filters.eq("_id", deviceId), Filters.eq("account_id", accountId)))
            .getDeletedCount()
        > 0;
  }

  @Override
  public void erase(UUID accountId) {
    devices.deleteMany(Filters.eq("account_id", accountId));
  }
}
