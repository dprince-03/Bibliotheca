package org.bibliotheca.books.domain;

import org.bibliotheca.platform.rules.Codes;
import org.bibliotheca.platform.rules.Texts;

/** Someone who made the book, as its cover names them. */
public record Contributor(String name, Role role) {

  /** What they did. */
  public enum Role {
    AUTHOR,
    ILLUSTRATOR,
    NARRATOR,
    TRANSLATOR,
    EDITOR;

    public static Role of(String code) {
      return Codes.parse(Role.class, code, "CONTRIBUTORS_INVALID", "A contributor's role");
    }

    public String code() {
      return Codes.of(this);
    }
  }

  public static final int MAX_NAME = 200;

  public Contributor {
    name = Texts.line(name, MAX_NAME, "CONTRIBUTORS_INVALID", "A contributor's name");
  }
}
