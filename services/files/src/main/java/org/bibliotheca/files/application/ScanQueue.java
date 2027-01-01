package org.bibliotheca.files.application;

/** The Rust worker's queue (files.scan.requested.v1). */
public interface ScanQueue {

  /**
   * @return false if the queue did not take it
   */
  boolean send(StoredFile file);
}
