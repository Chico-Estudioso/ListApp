package com.chicoestudioso.listapp.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.AiStructureTemplate
import com.chicoestudioso.listapp.data.AiTemplateViewModel
import com.chicoestudioso.listapp.ui.components.DictationButton
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor
import com.chicoestudioso.listapp.ui.theme.comicShadow
import com.chicoestudioso.listapp.ui.components.ComicAlertDialog
import com.chicoestudioso.listapp.ui.components.ComicButton
import com.chicoestudioso.listapp.ui.components.ComicOutlinedButton
import com.chicoestudioso.listapp.ui.components.ComicFloatingActionButton
import com.chicoestudioso.listapp.ui.components.ComicTopAppBar
import java.util.UUID
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiTemplatesScreen(
    viewModel: AiTemplateViewModel,
    onBack: () -> Unit
) {
    val comic = LocalComicColors.current
    val context = LocalContext.current
    val templates by viewModel.templates.collectAsState()

    var editorTemplate by remember { mutableStateOf<AiStructureTemplate?>(null) }
    var editorVisible by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AiStructureTemplate?>(null) }

    if (editorVisible) {
        AiTemplateEditorScreen(
            template = editorTemplate,
            onBack = {
                editorVisible = false
                editorTemplate = null
            },
            onSave = { saved ->
                viewModel.saveTemplate(saved)
                editorVisible = false
                editorTemplate = null
                Toast.makeText(context, "Plantilla guardada", Toast.LENGTH_SHORT).show()
            }
        )
        return
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = { Text("Plantillas de estructura", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a Proyectos IA")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = comic.yellow,
                    titleContentColor = comic.onColor(comic.yellow),
                    navigationIconContentColor = comic.onColor(comic.yellow),
                    actionIconContentColor = comic.onColor(comic.yellow)
                )
            )
        },
        floatingActionButton = {
            ComicFloatingActionButton(
                onClick = {
                    editorTemplate = null
                    editorVisible = true
                },
                containerColor = comic.pink,
                contentColor = comic.onColor(comic.pink)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Añadir plantilla de estructura")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Text(
                text = "Guarda aquí prompts y métodos de trabajo para tus proyectos IA. Copia una plantilla para pegarla en tu asistente, o vincúlala a un proyecto para que se incluya al exportar su Markdown.",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )

            if (templates.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("📋", style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "No hay plantillas todavía",
                        style = MaterialTheme.typography.headlineMedium,
                        color = comic.ink
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Pulsa + para crear una plantilla de estructura o prompt.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = comic.ink.copy(alpha = 0.7f)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(templates, key = { it.id }) { template ->
                        TemplateCard(
                            template = template,
                            onCopy = {
                                val clipboard =
                                    context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(
                                    ClipData.newPlainText(template.title, template.content)
                                )
                                Toast.makeText(context, "Plantilla copiada", Toast.LENGTH_SHORT).show()
                            },
                            onEdit = {
                                editorTemplate = template
                                editorVisible = true
                            },
                            onDelete = { deleting = template }
                        )
                    }
                }
            }
        }
    }

    deleting?.let { template ->
        ComicAlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("¿Eliminar plantilla?") },
            text = { Text("“${template.title.ifBlank { "Sin título" }}” se eliminará. Los proyectos que la tuvieran vinculada dejarán de incluirla al exportar.") },
            confirmButton = {
                ComicButton(onClick = {
                    viewModel.deleteTemplate(template.id)
                    deleting = null
                    Toast.makeText(context, "Plantilla eliminada", Toast.LENGTH_SHORT).show()
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun TemplateCard(
    template: AiStructureTemplate,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val comic = LocalComicColors.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .comicShadow(comic.ink, RoundedCornerShape(20.dp), 4.dp, 4.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(2.5.dp, comic.ink),
        colors = CardDefaults.cardColors(containerColor = comic.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = template.title.ifBlank { "Plantilla sin título" },
                style = MaterialTheme.typography.titleMedium,
                color = comic.ink,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = template.content.replace('\n', ' ').take(220),
                style = MaterialTheme.typography.bodySmall,
                color = comic.ink.copy(alpha = 0.78f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ComicOutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = "Copiar plantilla ${template.title}" }
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text("Copiar")
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Editar plantilla ${template.title}",
                        tint = comic.blue
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Eliminar plantilla ${template.title}",
                        tint = comic.danger
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiTemplateEditorScreen(
    template: AiStructureTemplate?,
    onBack: () -> Unit,
    onSave: (AiStructureTemplate) -> Unit
) {
    val comic = LocalComicColors.current
    var title by remember(template?.id) { mutableStateOf(template?.title ?: "") }
    var content by remember(template?.id) { mutableStateOf(template?.content ?: "") }
    var showError by remember(template?.id) { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = {
                    Text(
                        if (template == null) "Nueva plantilla" else "Editar plantilla",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver sin guardar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = comic.yellow,
                    titleContentColor = comic.onColor(comic.yellow),
                    navigationIconContentColor = comic.onColor(comic.yellow),
                    actionIconContentColor = comic.onColor(comic.yellow)
                ),
                actions = {
                    IconButton(onClick = {
                        if (title.isBlank() || content.isBlank()) {
                            showError = true
                        } else {
                            val now = System.currentTimeMillis()
                            onSave(
                                AiStructureTemplate(
                                    id = template?.id ?: UUID.randomUUID().toString(),
                                    title = title.trim(),
                                    content = content.trim(),
                                    createdAt = template?.createdAt ?: now,
                                    updatedAt = now
                                )
                            )
                        }
                    }) {
                        Icon(Icons.Default.Check, contentDescription = "Guardar plantilla")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    showError = false
                },
                label = { Text("Título de la plantilla") },
                isError = showError && title.isBlank(),
                trailingIcon = {
                    DictationButton(
                        currentText = title,
                        onTextChange = {
                            title = it
                            showError = false
                        },
                        fieldDescription = "el título de la plantilla"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Contenido / prompt (admite Markdown y marcadores como [AUTOR], [REPO] o [STACK])",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
            if (showError && (title.isBlank() || content.isBlank())) {
                Text(
                    text = "Escribe un título y el contenido de la plantilla",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            OutlinedTextField(
                value = content,
                onValueChange = {
                    content = it
                    showError = false
                },
                label = { Text("Prompt o método de estructura") },
                trailingIcon = {
                    DictationButton(
                        currentText = content,
                        onTextChange = {
                            content = it
                            showError = false
                        },
                        fieldDescription = "el contenido de la plantilla"
                    )
                },
                minLines = 14,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp)
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
