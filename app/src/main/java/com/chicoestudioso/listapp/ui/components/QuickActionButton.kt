package com.chicoestudioso.listapp.ui.components

import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription

/** Botón ⚡ de la barra superior para abrir el diálogo de acción rápida. */
@Composable
fun QuickActionButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Text(
            text = "⚡",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = "Acción rápida"
            }
        )
    }
}
