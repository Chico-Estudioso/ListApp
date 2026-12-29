package com.chicoestudioso.listapp.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.AutoCapitalize
import com.chicoestudioso.listapp.data.TextToMarkdown
import com.chicoestudioso.listapp.ui.theme.LocalComicColors

/** Convierte cualquier texto pegado en Markdown limpio, con opción de copiarlo. */
@Composable
fun MarkdownConverterDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }

    ComicAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Convertir texto a Markdown", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Pega un texto normal y lo convertiremos en Markdown: títulos, listas, " +
                        "etiquetas «Clave: valor», párrafos y enlaces.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = AutoCapitalize.apply(input, it)
                        copied = false
                    },
                    label = { Text("Texto original") },
                    placeholder = { Text("Pega aquí el texto que quieres convertir...") },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth()
                )
                ComicButton(
                    onClick = {
                        output = TextToMarkdown.convert(input)
                        copied = false
                    },
                    enabled = input.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("✨ Convertir a Markdown")
                }
                OutlinedTextField(
                    value = output,
                    onValueChange = {},
                    label = { Text("Resultado Markdown") },
                    readOnly = true,
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ComicOutlinedButton(
                        onClick = {
                            val clipboard =
                                context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Markdown", output))
                            copied = true
                            Toast.makeText(context, "Markdown copiado", Toast.LENGTH_SHORT).show()
                        },
                        enabled = output.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Copiar")
                    }
                    ComicOutlinedButton(
                        onClick = {
                            input = ""
                            output = ""
                            copied = false
                        },
                        enabled = input.isNotBlank() || output.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Limpiar")
                    }
                }
                if (copied) {
                    Text(
                        "Markdown copiado al portapapeles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.green,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
