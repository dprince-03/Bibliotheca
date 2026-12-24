package org.bibliotheca.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Placeholder start screen. Interface text moves to the translation files with the first real screen. */
@Composable
fun App() {
  MaterialTheme {
    Surface(Modifier.fillMaxSize()) {
      Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Bibliotheca", style = MaterialTheme.typography.headlineMedium)
        AccountType.entries.forEach { Text(it.label) }
      }
    }
  }
}
