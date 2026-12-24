package org.bibliotheca.mobile

import kotlin.test.Test
import kotlin.test.assertEquals

class AccountTypeTest {
  @Test
  fun hasTheFourAccountTypes() {
    assertEquals(listOf("Reader", "Author", "Library", "School"), AccountType.entries.map { it.label })
  }
}
