package org.bibliotheca.email.infrastructure;

import jakarta.mail.MessagingException;
import jakarta.mail.SendFailedException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.UUID;
import org.bibliotheca.email.application.Mailer;
import org.bibliotheca.email.domain.NotSent;
import org.bibliotheca.email.domain.NotSent.Reason;
import org.bibliotheca.email.domain.Rendered;
import org.eclipse.angus.mail.smtp.SMTPAddressFailedException;
import org.eclipse.angus.mail.smtp.SMTPSendFailedException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

/** Sends over SMTP: to Resend, or to Mailpit on a developer's machine. */
public final class SmtpMailer implements Mailer {

  /** Resend sends one email per key in 24 hours (resend.com/docs, "Idempotency Keys"). */
  private static final String IDEMPOTENCY_KEY = "Resend-Idempotency-Key";

  private final JavaMailSender smtp;
  private final InternetAddress from;

  public SmtpMailer(JavaMailSender smtp, InternetAddress from) {
    this.smtp = smtp;
    this.from = from;
  }

  @Override
  public void send(UUID id, String to, Rendered words) {
    MimeMessage message = smtp.createMimeMessage();
    try {
      MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
      helper.setFrom(from);
      helper.setTo(address(to));
      helper.setSubject(words.subject());
      helper.setText(words.text(), words.html());
      message.setHeader(IDEMPOTENCY_KEY, id.toString());
      message.setHeader("Auto-Submitted", "auto-generated"); // no out-of-office replies (RFC 3834)
    } catch (MessagingException e) {
      throw new NotSent(Reason.UNEXPECTED);
    }
    try {
      smtp.send(message);
    } catch (MailException e) {
      throw new NotSent(reason(e)); // without the cause: it quotes the address
    }
  }

  /** One address, strictly: a list or a line break here would write to someone else. */
  private static InternetAddress address(String to) {
    try {
      InternetAddress address = new InternetAddress(to, true);
      if (!to.equals(address.getAddress())) {
        throw new NotSent(Reason.ADDRESS_REFUSED);
      }
      return address;
    } catch (MessagingException e) {
      throw new NotSent(Reason.ADDRESS_REFUSED);
    }
  }

  /** SMTP codes: 5xx is a refusal for good, 4xx is "try later" (RFC 5321). */
  private static Reason reason(MailException e) {
    Exception cause =
        e instanceof MailSendException failed && failed.getMessageExceptions().length > 0
            ? failed.getMessageExceptions()[0]
            : null;
    for (Exception x = cause; x != null; ) {
      if (x instanceof SMTPAddressFailedException refused) {
        return refused.getReturnCode() >= 500
            ? Reason.ADDRESS_REFUSED
            : Reason.PROVIDER_UNAVAILABLE;
      }
      if (x instanceof SMTPSendFailedException refused && refused.getReturnCode() >= 500) {
        return Reason.EMAIL_REFUSED;
      }
      x = x instanceof SendFailedException s ? s.getNextException() : null;
    }
    return Reason.PROVIDER_UNAVAILABLE;
  }
}
