package org.bibliotheca.users.application;

/**
 * One field of a JSON Merge Patch (RFC 7396, docs/API.md): left out (keep it), null (clear it), or
 * a new value.
 */
public record Change<T>(boolean given, T value) {

  private static final Change<?> KEEP = new Change<>(false, null);

  @SuppressWarnings("unchecked")
  public static <T> Change<T> keep() {
    return (Change<T>) KEEP;
  }

  public static <T> Change<T> to(T value) {
    return new Change<>(true, value);
  }

  public T or(T current) {
    return given ? value : current;
  }
}
