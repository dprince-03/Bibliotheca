package org.bibliotheca.notification.domain;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * One message in a person's in-app list. It holds a type and IDs, never text: the client writes the
 * words in the person's language and opens the screen where they can act (NTF-04).
 *
 * @param payloadIds what it is about, such as {@code session_id}
 * @param readAt null until the person has read it
 */
public record InboxItem(
    UUID id,
    UUID accountId,
    String type,
    Map<String, String> payloadIds,
    Instant createdAt,
    Instant readAt) {}
