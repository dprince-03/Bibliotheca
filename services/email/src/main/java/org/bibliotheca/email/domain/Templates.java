package org.bibliotheca.email.domain;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bibliotheca.email.domain.NotSent.Reason;

/**
 * The words of each email: one plain file per template and language, {@code
 * templates/<language>/<template>.txt}. The first line is the subject. Paragraphs are separated by
 * an empty line, and a line {@code [Label]} is a button to the secret link. Both the text and the
 * HTML come from that one file, so they always say the same.
 */
public final class Templates {

  private static final String DEFAULT_LANGUAGE = "en";

  /** What a template needs besides words: a secret link, and the values its words name. */
  private record Needs(boolean link, Set<String> values) {}

  private static final Needs LINK = new Needs(true, Set.of());
  private static final Needs NOTHING = new Needs(false, Set.of());

  private static final Map<String, Needs> NEEDS =
      Map.ofEntries(
          Map.entry("verify_email", LINK),
          Map.entry("reset_password", LINK),
          Map.entry("already_registered", NOTHING),
          Map.entry("sign_in_locked", NOTHING),
          Map.entry("password_changed", NOTHING),
          Map.entry("new_sign_in", NOTHING),
          Map.entry("staff_invitation", new Needs(true, Set.of("tenant_name", "role"))),
          Map.entry("application_approved", NOTHING),
          Map.entry("application_rejected", NOTHING),
          Map.entry("application_needs_information", NOTHING));

  /** In a template's words, such as {@code {tenant_name}}. Never in a subject. */
  private static final Pattern VALUE = Pattern.compile("\\{([a-z_]+)}");

  private static final int VALUE_MAX = 200;

  private record Source(String language, String subject, List<String> paragraphs) {}

  private final Map<String, Source> sources = new ConcurrentHashMap<>();

  public static Set<String> codes() {
    return NEEDS.keySet();
  }

  /**
   * The language asked for, then its base ({@code pt} for {@code pt-BR}), then English.
   *
   * @throws NotSent {@code JOB_INVALID} for an unknown template, a link missing, unexpected or not
   *     a web address, or values that are not the ones the words name
   */
  public Rendered render(
      String template, String language, String link, Map<String, String> values) {
    Needs needs = NEEDS.get(template);
    if (needs == null
        || needs.link() != (link != null)
        || (link != null && !isWebAddress(link))
        || !needs.values().equals(values.keySet())
        || !values.values().stream().allMatch(Templates::isPlain)) {
      throw new NotSent(Reason.JOB_INVALID);
    }
    Source source = source(template, language);
    if (source == null) {
      throw new IllegalStateException("no English words for template " + template);
    }
    Map<String, String> words = words(source.language(), values);
    return new Rendered(source.subject(), text(source, link, words), html(source, link, words));
  }

  /** People chose some of these, so nothing that could hide or break up the words around them. */
  private static boolean isPlain(String value) {
    return !value.isBlank()
        && value.length() <= VALUE_MAX
        && value
            .codePoints()
            .noneMatch(c ->
                Character.isISOControl(c)
                    || Character.getType(c) == Character.FORMAT
                    || Character.getType(c) == Character.LINE_SEPARATOR
                    || Character.getType(c) == Character.PARAGRAPH_SEPARATOR);
  }

  /** A role code becomes that language's words for it. */
  private Map<String, String> words(String language, Map<String, String> values) {
    String role = values.get("role");
    if (role == null) {
      return values;
    }
    Source named = role.matches("[a-z_]+") ? source("role." + role, language) : null;
    if (named == null) {
      throw new NotSent(Reason.JOB_INVALID);
    }
    Map<String, String> out = new HashMap<>(values);
    out.put("role", named.subject());
    return out;
  }

  /** Once over the template's own words, so a value that looks like a name stays as it is. */
  private static String fill(String paragraph, Map<String, String> words) {
    return VALUE
        .matcher(paragraph)
        .replaceAll(m -> Matcher.quoteReplacement(words.get(m.group(1))));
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
    return null;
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

  private static String text(Source source, String link, Map<String, String> words) {
    StringBuilder out = new StringBuilder();
    for (String p : source.paragraphs()) {
      out.append(isButton(p) ? label(p) + ":\n" + link : fill(p, words)).append("\n\n");
    }
    return out.toString().strip() + "\n";
  }

  /** Plain HTML that reads well at any size and contrast; the designer's layout comes later. */
  private static String html(Source source, String link, Map<String, String> words) {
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
        body.append("<p>").append(escape(fill(p, words)).replace("\n", " ")).append("</p>\n");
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
