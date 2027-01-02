package org.bibliotheca.books.application;

/**
 * What the current transaction may see beyond its caller's own tenant. Row-level security reads
 * this (V1__baseline.sql); it ends with the transaction. Call only inside one.
 */
public interface Scopes {

  /** Every published book. */
  void publicPages();

  /** Every book, for another service. */
  void services();
}
