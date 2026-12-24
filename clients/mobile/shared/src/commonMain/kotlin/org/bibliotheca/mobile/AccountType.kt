package org.bibliotheca.mobile

/** The four account types (docs/GLOSSARY.md). One app serves them all, switched in the app. */
enum class AccountType(val label: String) {
  Reader("Reader"),
  Author("Author"),
  Library("Library"),
  School("School"),
}
