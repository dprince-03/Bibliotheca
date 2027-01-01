package org.bibliotheca.files.application;

/**
 * What the current transaction may see beyond its caller's own files. Row-level security reads it
 * (V1__baseline.sql), and it ends with the transaction. Call only inside one.
 */
public interface Scopes {

  /** Every file: for the scan, the clean-up, and after something else decides who may see one. */
  void everyFile();
}
