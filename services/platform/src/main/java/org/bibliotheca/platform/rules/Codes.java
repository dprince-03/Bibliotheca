package org.bibliotheca.platform.rules;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/** Enums as the lower snake case codes that the API and the database use. */
public final class Codes {

  private Codes() {}

  public static String of(Enum<?> value) {
    return value.name().toLowerCase(Locale.ROOT);
  }

  public static <E extends Enum<E>> E parse(
      Class<E> type, String code, String problem, String what) {
    return Arrays.stream(type.getEnumConstants())
        .filter(value -> of(value).equals(code))
        .findFirst()
        .orElseThrow(() ->
            new InvalidValue(
                problem,
                what
                    + " must be one of: "
                    + Arrays.stream(type.getEnumConstants())
                        .map(Codes::of)
                        .collect(Collectors.joining(", "))
                    + "."));
  }
}
