package org.bibliotheca.notification.application;

import java.util.Map;
import java.util.UUID;

/** Hands emails to the email service. Returns only once the queue has the job. */
public interface EmailQueue {

  /** Urgent messages have their own queue, so bulk ones never delay them (NTF-03). */
  enum Priority {
    URGENT,
    BULK
  }

  /**
   * @param id the same for a repeat of the same email, so the email service sends it once
   * @param accountId null when the address may have no account
   * @param link a secret link, or null
   * @param values what the words name, such as {@code tenant_name}
   */
  record Email(
      UUID id,
      UUID accountId,
      String to,
      String template,
      String language,
      String link,
      Map<String, String> values) {

    /** The address, the link and the values stay out of logs. */
    @Override
    public String toString() {
      return "Email[accountId=" + accountId + ", template=" + template + "]";
    }
  }

  /**
   * @throws QueueUnavailable if the queue did not take the job
   */
  void send(Email email, Priority priority);

  /** The queue is down or did not confirm the job. */
  final class QueueUnavailable extends RuntimeException {
    public QueueUnavailable(Throwable cause) {
      super("the email queue did not take the job", cause);
    }
  }
}
