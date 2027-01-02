package org.bibliotheca.platform.web;

import java.util.List;
import java.util.function.Function;

/** One page of a list (docs/API.md). */
public record Page<T>(List<T> items, String nextCursor) {

  /**
   * @param rows one more than {@code limit} was asked for, which tells whether there is a next page
   * @param cursor what the next request sends to start after a row
   */
  public static <R, T> Page<T> of(
      List<R> rows, int limit, Function<R, T> body, Function<R, String> cursor) {
    boolean more = rows.size() > limit;
    List<R> shown = more ? rows.subList(0, limit) : rows;
    return new Page<>(
        shown.stream().map(body).toList(), more ? cursor.apply(shown.getLast()) : null);
  }
}
