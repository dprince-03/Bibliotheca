/**
 * Shared plumbing for Bibliotheca's Java services (ADR 0020): IDs, the caller, row-level security,
 * problem details, the token check, the outbox and processed events.
 *
 * <p>No business rules, no domain types and no contract messages live here. Each part switches on
 * only when the service has the matching Spring Boot starter.
 */
package org.bibliotheca.platform;
