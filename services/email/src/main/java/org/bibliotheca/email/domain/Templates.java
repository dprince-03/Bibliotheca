package org.bibliotheca.email.domain;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bibliotheca.email.domain.NotSent.Reason;

/**
 * The words of each email: one plain file per template and language, {@code
 * templates/<language>/<template>.txt}. The first line is the subject. Paragraphs are separated by
 * an empty line, and a line {@code [Label]} is a button to the secret link. Both the text and the
 * HTML come from that one file, so they always say the same.
 */
public final class Templates {

  private static final String DEFAULT_LANGUAGE = "en";

  /** Every template, and whether it carries a link. */
  private static final Map<String, Boolean> HAS_LINK =
      Map.of(
          "verify_email", true,
          "reset_password", true,
          "already_registered", false,
          "sign_in_locked", false,
          "password_changed", false,
          "new_sign_in", false);

  private record Source(String language, String subject, List<String> paragraphs) {}

  private final Map<String, Source> sources = new ConcurrentHashMap<>();

  public static Set<String> codes() {
    return HAS_LINK.keySet();
  }

  /**
   * The language asked for, then its base ({@code pt} for {@code pt-BR}), then English.
   *
   * @throws NotSent {@code JOB_INVALID} for an unknown template, or a link missing, unexpected or
   *     not a web address
   */
  public Rendered render(String template, String language, String link) {
    Boolean hasLink = HAS_LINK.get(template);
    if (hasLink == null || hasLink != (link != null) || (link != null && !isWebAddress(link))) {
      throw new NotSent(Reason.JOB_INVALID);
    }
    Source source = source(template, language);
    return new Rendered(source.subject(), text(source, link), html(source, link));
  }

  private static boolean isWebAddress(String link) {
    return link.matches("https?://[^\\s\"<>]+");
  }

  private Source source(String template, String language) {
    List<String> tries = new ArrayList<>();
    if (language != null && language.matches("[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})*")) {
      String tag = language.toLowerCase(Locale.ROOT);
      tries.add(tag);
      tries.add(tag.split("-")[0]);
    }
    tries.add(DEFAULT_LANGUAGE);
    for (String tag : tries) {
      String path = tag + "/" + template;
      Source found = sources.get(path);
      if (found == null) {
        found = read(tag, path);
        if (found != null) {
          sources.put(path, found);
        }
      }
      if (found != null) {
        return found;
      }
    }
    throw new IllegalStateException("no English words for template " + template);
  }

  private static Source read(String language, String path) {
    try (InputStream in = Templates.class.getResourceAsStream("/templates/" + path + ".txt")) {
      if (in == null) {
        return null;
      }
      String all = new String(in.readAllBytes(), StandardCharsets.UTF_8).strip();
      List<String> parts = List.of(all.split("\\n\\s*\\n"));
      return new Source(language, parts.getFirst(), parts.subList(1, parts.size()));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static boolean isButton(String paragraph) {
    return paragraph.startsWith("[") && paragraph.endsWith("]");
  }

  private static String label(String paragraph) {
    return paragraph.substring(1, paragraph.length() - 1);
  }

  private static String text(Source source, String link) {
    StringBuilder out = new StringBuilder();
    for (String p : source.paragraphs()) {
      out.append(isButton(p) ? label(p) + ":\n" + link : p).append("\n\n");
    }
    return out.toString().strip() + "\n";
  }

  /** Plain HTML that reads well at any size and contrast; the designer's layout comes later. */
  private static String html(Source source, String link) {
    StringBuilder body = new StringBuilder();
    for (String p : source.paragraphs()) {
      if (isButton(p)) {
        body.append("<p><a href=\"")
            .append(escape(link))
            .append(
                "\" style=\"display:inline-block;padding:12px 20px;background:#1a1a1a;"
                    + "color:#ffffff;border-radius:6px\">")
            .append(escape(label(p)))
            .append("</a></p>\n");
      } else {
        body.append("<p>").append(escape(p).replace("\n", " ")).append("</p>\n");
      }
    }
    return "<!doctype html>\n<html lang=\""
        + source.language()
        + "\">\n<head><meta charset=\"utf-8\"><title>"
        + escape(source.subject())
        + "</title></head>\n"
        + "<body style=\"margin:0;padding:24px;background:#ffffff;color:#1a1a1a;"
        + "font:16px/1.5 sans-serif\">\n<div style=\"max-width:560px;margin:0 auto\">\n"
        + body
        + "</div>\n</body>\n</html>\n";
  }

  private static String escape(String s) {
    return s.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;");
  }
}
