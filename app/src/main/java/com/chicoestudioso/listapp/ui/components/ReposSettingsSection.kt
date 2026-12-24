package com.chicoestudioso.listapp.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chicoestudioso.listapp.repos.RepoAiClient
import com.chicoestudioso.listapp.repos.RepoAiProvider
import com.chicoestudioso.listapp.repos.RepoNewsViewModel
import com.chicoestudioso.listapp.ui.theme.LocalComicColors

@Composable
fun ReposSettingsSection() {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val viewModel: RepoNewsViewModel = viewModel()
    val state by viewModel.state.collectAsState()

    val initialAi = remember { RepoAiClientDefaults.fromViewModel(state) }
    var provider by remember { mutableStateOf(initialAi.provider) }
    var model by remember {
        mutableStateOf(initialAi.model.ifBlank { RepoAiClient.defaultModel(initialAi.provider) })
    }
    var baseUrl by remember { mutableStateOf(initialAi.baseUrl) }
    var keyInput by remember { mutableStateOf("") }
    var tokenInput by remember { mutableStateOf("") }
    var showTokenField by remember { mutableStateOf(!state.githubTokenConfigured) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Novedades de repos", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Repositorios vigilados en la pestaña Repos. La API pública de GitHub no necesita token; con un token de solo lectura puedes seguir repos privados y evitas el límite anónimo.",
            style = MaterialTheme.typography.bodySmall,
            color = comic.muted
        )
        Spacer(Modifier.height(8.dp))

        ReposSwitchRow(
            title = "Avisarme de novedades",
            subtitle = "Notificación agrupada cuando haya releases, PRs, issues, commits o forks nuevos",
            checked = state.notifyEnabled,
            description = "Avisos de novedades de repositorios",
            onCheckedChange = { viewModel.setNotifyEnabled(it) }
        )

        Spacer(Modifier.height(8.dp))
        Text("Token de GitHub (opcional)", style = MaterialTheme.typography.bodySmall, color = comic.muted)
        if (state.githubTokenConfigured && !showTokenField) {
            Spacer(Modifier.height(4.dp))
            Text("Token guardado", style = MaterialTheme.typography.bodySmall, color = comic.muted)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ComicOutlinedButton(
                    onClick = { showTokenField = true },
                    modifier = Modifier.weight(1f)
                ) { Text("Cambiar token") }
                ComicOutlinedButton(
                    onClick = {
                        viewModel.clearGithubToken()
                        tokenInput = ""
                        showTokenField = true
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Quitar") }
            }
        } else {
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = tokenInput,
                onValueChange = { tokenInput = it },
                label = { Text("Token de GitHub") },
                placeholder = { Text("github_pat_… o ghp_…") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ComicButton(
                    onClick = {
                        viewModel.saveGithubToken(tokenInput)
                        if (tokenInput.isNotBlank()) {
                            tokenInput = ""
                            showTokenField = false
                        }
                    },
                    enabled = tokenInput.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) { Text("Guardar token") }
                if (state.githubTokenConfigured) {
                    ComicOutlinedButton(
                        onClick = {
                            showTokenField = false
                            tokenInput = ""
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancelar") }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Traducción y resumen con IA (opcional)", style = MaterialTheme.typography.bodySmall, color = comic.muted)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RepoAiProvider.entries.forEach { option ->
                FilterChip(
                    selected = provider == option,
                    onClick = {
                        if (provider != option) {
                            val previousDefault = RepoAiClient.defaultModel(provider)
                            provider = option
                            if (option == RepoAiProvider.NONE) {
                                model = ""
                                baseUrl = ""
                            } else if (model.isBlank() || model == previousDefault) {
                                model = RepoAiClient.defaultModel(option)
                            }
                            if (option != RepoAiProvider.OPENAI_COMPATIBLE) baseUrl = ""
                        }
                    },
                    label = { Text(option.label) }
                )
            }
        }

        if (provider != RepoAiProvider.NONE) {
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = { Text("Clave de API") },
                placeholder = {
                    Text(if (state.aiKeyConfigured) "Clave guardada; pega otra para cambiarla" else "Pega tu API key")
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Modelo") },
                placeholder = { Text(RepoAiClient.defaultModel(provider)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (provider == RepoAiProvider.OPENAI_COMPATIBLE) {
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("URL base (opcional)") },
                    placeholder = { Text("https://api.openai.com/v1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ComicButton(
                onClick = {
                    viewModel.saveAiSettings(provider, keyInput, model, baseUrl)
                    if (keyInput.isNotBlank() && provider != RepoAiProvider.NONE) keyInput = ""
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (provider == RepoAiProvider.NONE) "Usar solo traducción local" else "Guardar IA")
            }
            if (state.aiKeyConfigured) {
                ComicOutlinedButton(
                    onClick = {
                        viewModel.clearAiKey()
                        provider = RepoAiProvider.NONE
                        model = ""
                        baseUrl = ""
                        keyInput = ""
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Quitar clave") }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Sin IA se usa traducción local con ML Kit y un resumen extractivo (gratis). Con IA se traduce y resume mejor; hay un límite de ${com.chicoestudioso.listapp.repos.ReposRepository.MAX_AI_CALLS_PER_DAY} llamadas al día y, si falla o se agota, se vuelve al plan local.",
            style = MaterialTheme.typography.bodySmall,
            color = comic.muted
        )

        state.lastAiError?.let { message ->
            Spacer(Modifier.height(4.dp))
            Text(
                "Último aviso de IA: $message",
                style = MaterialTheme.typography.bodySmall,
                color = comic.danger,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(
            "El token, la clave de IA y los repositorios se guardan solo en este móvil; token y clave van cifrados y no entran en backups ni en la sincronización web.",
            style = MaterialTheme.typography.bodySmall,
            color = comic.muted
        )

        state.message?.let { message ->
            Spacer(Modifier.height(4.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = comic.ink,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        state.error?.let { error ->
            Spacer(Modifier.height(4.dp))
            Text(
                error,
                style = MaterialTheme.typography.bodySmall,
                color = comic.danger,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}

private data class RepoAiClientDefaults(
    val provider: RepoAiProvider,
    val model: String,
    val baseUrl: String
) {
    companion object {
        fun fromViewModel(state: com.chicoestudioso.listapp.repos.ReposUiState) = RepoAiClientDefaults(
            provider = state.aiSettings.provider,
            model = state.aiSettings.model,
            baseUrl = state.aiSettings.baseUrl
        )
    }
}

@Composable
private fun ReposSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    description: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val comic = LocalComicColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = comic.muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = description }
        )
    }
}
