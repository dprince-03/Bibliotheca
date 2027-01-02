package org.bibliotheca.books.domain;

import java.util.UUID;

/**
 * One format of a book.
 *
 * @param id null for one that is not saved yet
 * @param isbn null when it has none
 */
public record BookFormat(UUID id, FormatType type, Isbn isbn) {}
