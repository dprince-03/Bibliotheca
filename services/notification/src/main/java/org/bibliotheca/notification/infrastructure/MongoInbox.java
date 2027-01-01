package org.bibliotheca.notification.infrastructure;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.bibliotheca.notification.application.Inbox;
import org.bibliotheca.notification.domain.InboxItem;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

/** The {@code inbox} collection (docs/DATA_MODEL.md). IDs are UUIDv7, so ID order is time order. */
@Component
class MongoInbox implements Inbox {

  /** Proposed 2027-01-01: MongoDB removes older items itself. */
  private static final Duration KEPT = Duration.ofDays(90);

  private final MongoCollection<Document> items;

  MongoInbox(MongoTemplate mongo) {
    items = mongo.getCollection("inbox");
    items.createIndex(Indexes.descending("account_id", "_id"));
    items.createIndex(Indexes.ascending("event_id"), new IndexOptions().unique(true));
    items.createIndex(
        Indexes.ascending("created_at"),
        new IndexOptions().expireAfter(KEPT.toSeconds(), TimeUnit.SECONDS));
  }

  /** An upsert that changes nothing when the event is already there. */
  @Override
  public void add(InboxItem item, UUID eventId) {
    items.updateOne(
        Filters.eq("event_id", eventId),
        Updates.combine(
            Updates.setOnInsert("_id", item.id()),
            Updates.setOnInsert("account_id", item.accountId()),
            Updates.setOnInsert("type", item.type()),
            Updates.setOnInsert("payload_ids", new Document(item.payloadIds())),
            Updates.setOnInsert("created_at", Date.from(item.createdAt())),
            Updates.setOnInsert("read_at", null)),
        new com.mongodb.client.model.UpdateOptions().upsert(true));
  }

  @Override
  public List<InboxItem> newestFirst(UUID accountId, UUID before, int limit) {
    Bson mine = Filters.eq("account_id", accountId);
    return items
        .find(before == null ? mine : Filters.and(mine, Filters.lt("_id", before)))
        .sort(Sorts.descending("_id"))
        .limit(limit)
        .map(MongoInbox::item)
        .into(new ArrayList<>());
  }

  @Override
  public long unread(UUID accountId) {
    return items.countDocuments(
        Filters.and(Filters.eq("account_id", accountId), Filters.eq("read_at", null)));
  }

  @Override
  public Optional<InboxItem> mark(UUID accountId, UUID itemId, Instant readAt) {
    Document changed =
        items.findOneAndUpdate(
            Filters.and(Filters.eq("_id", itemId), Filters.eq("account_id", accountId)),
            Updates.set("read_at", readAt == null ? null : Date.from(readAt)),
            new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
    return Optional.ofNullable(changed).map(MongoInbox::item);
  }

  @Override
  public void markReadUpTo(UUID accountId, UUID itemId, Instant readAt) {
    items.updateMany(
        Filters.and(
            Filters.eq("account_id", accountId),
            Filters.lte("_id", itemId),
            Filters.eq("read_at", null)),
        Updates.set("read_at", Date.from(readAt)));
  }

  @Override
  public void erase(UUID accountId) {
    items.deleteMany(Filters.eq("account_id", accountId));
  }

  @SuppressWarnings("unchecked")
  private static InboxItem item(Document d) {
    Date readAt = d.getDate("read_at");
    return new InboxItem(
        d.get("_id", UUID.class),
        d.get("account_id", UUID.class),
        d.getString("type"),
        (Map<String, String>) (Map<?, ?>) d.get("payload_ids", Document.class),
        d.getDate("created_at").toInstant(),
        readAt == null ? null : readAt.toInstant());
  }
}
