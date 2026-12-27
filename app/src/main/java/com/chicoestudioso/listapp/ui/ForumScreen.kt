package com.chicoestudioso.listapp.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chicoestudioso.listapp.data.PortfolioApi
import com.chicoestudioso.listapp.data.PortfolioComment
import com.chicoestudioso.listapp.data.PortfolioMember
import com.chicoestudioso.listapp.data.PortfolioThread
import com.chicoestudioso.listapp.data.PortfolioUiState
import com.chicoestudioso.listapp.data.PortfolioViewModel
import com.chicoestudioso.listapp.ui.components.DictationButton
import com.chicoestudioso.listapp.ui.components.LinkifiedText
import com.chicoestudioso.listapp.ui.components.MarkdownText
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor
import com.chicoestudioso.listapp.ui.theme.comicShadow
import com.chicoestudioso.listapp.ui.components.ComicAlertDialog
import com.chicoestudioso.listapp.ui.components.ComicButton
import com.chicoestudioso.listapp.ui.components.ComicOutlinedButton
import com.chicoestudioso.listapp.ui.components.ComicTopAppBar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.text.input.KeyboardCapitalization

/**
 * Cuenta web del portfolio y foro de la categoría ListApp.
 * Permite iniciar sesión con la cuenta del blog secreto, ver hilos, responder y abrir hilos
 * nuevos (que quedan pendientes de revisión en la web).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForumScreen(
    onBack: () -> Unit,
    viewModel: PortfolioViewModel = viewModel()
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val state by viewModel.state.collectAsState()
    var selectedThread by remember { mutableStateOf<PortfolioThread?>(null) }
    var showNewThread by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.syncSession() }
    LaunchedEffect(state.session?.userId) {
        if (state.session == null) {
            selectedThread = null
            showNewThread = false
        }
    }

    val session = state.session
    val member = state.member

    if (session != null && member?.isActive == true) {
        val activeThread = selectedThread
        if (activeThread != null) {
            ThreadDetailScreen(
                thread = activeThread,
                viewModel = viewModel,
                onBack = { selectedThread = null }
            )
            return
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = { Text("Foro ListApp", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                actions = {
                    if (session != null) {
                        IconButton(
                            onClick = { viewModel.refresh() },
                            enabled = !state.loading
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Actualizar foro")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = comic.yellow,
                    titleContentColor = comic.onColor(comic.yellow),
                    navigationIconContentColor = comic.onColor(comic.yellow),
                    actionIconContentColor = comic.onColor(comic.yellow)
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                session == null -> LoginContent(
                    state = state,
                    onSignIn = { email, password -> viewModel.signIn(email, password) },
                    onOpenWeb = { openBrowser(context, PortfolioApi.WEB_ENTER_URL) }
                )

                state.loading && member == null -> CenteredMessage(
                    "Cargando cuenta del portfolio…",
                    showProgress = true
                )

                member == null -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = state.error ?: "No se pudo comprobar tu cuenta del portfolio.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = comic.danger,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ComicButton(onClick = { viewModel.refresh() }) { Text("Reintentar") }
                        ComicOutlinedButton(onClick = { viewModel.logout() }) { Text("Cerrar sesión") }
                    }
                }

                else -> LoggedInContent(
                    state = state,
                    member = member,
                    context = context,
                    onNewThread = { showNewThread = true },
                    onOpenThread = { selectedThread = it },
                    onRefresh = { viewModel.refresh() },
                    onLogout = { viewModel.logout() },
                    onOpenWeb = { openBrowser(context, PortfolioApi.WEB_URL) }
                )
            }
        }
    }

    if (showNewThread && member?.isActive == true) {
        NewThreadDialog(
            viewModel = viewModel,
            onDismiss = { showNewThread = false }
        )
    }
}

@Composable
private fun LoginContent(
    state: PortfolioUiState,
    onSignIn: (String, String) -> Unit,
    onOpenWeb: () -> Unit
) {
    val comic = LocalComicColors.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val canSubmit = email.isNotBlank() && password.isNotBlank() && !state.signingIn

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Cuenta del portfolio",
            style = MaterialTheme.typography.headlineMedium,
            color = comic.ink,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Inicia sesión con la misma cuenta del blog secreto de portfolio-maurosh.web.app " +
                "para ver y escribir en el foro de la categoría ListApp.",
            style = MaterialTheme.typography.bodyMedium,
            color = comic.ink
        )

        state.error?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = comic.danger,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Correo electrónico") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        ComicButton(
            onClick = { onSignIn(email.trim(), password) },
            enabled = canSubmit,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.signingIn) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = comic.paper
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(if (state.signingIn) "Conectando…" else "Iniciar sesión")
        }
        ComicOutlinedButton(
            onClick = onOpenWeb,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Abrir la web del portfolio")
        }
        Text(
            text = "¿No tienes cuenta o está pendiente de aprobación? Regístrate o pide la " +
                "aprobación desde la web secreta. Los hilos de miembros pasan por revisión.",
            style = MaterialTheme.typography.bodySmall,
            color = comic.muted
        )
    }
}

@Composable
private fun LoggedInContent(
    state: PortfolioUiState,
    member: PortfolioMember,
    context: Context,
    onNewThread: () -> Unit,
    onOpenThread: (PortfolioThread) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onOpenWeb: () -> Unit
) {
    val comic = LocalComicColors.current
    val session = state.session

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .comicShadow(comic.ink, RoundedCornerShape(20.dp), 4.dp, 4.dp),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(2.dp, comic.ink),
            colors = CardDefaults.cardColors(containerColor = comic.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = member.displayName.ifBlank { "Miembro" },
                            style = MaterialTheme.typography.titleMedium,
                            color = comic.ink,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = member.email.ifBlank { session?.email.orEmpty() },
                            style = MaterialTheme.typography.bodySmall,
                            color = comic.muted
                        )
                    }
                    Text(
                        text = memberStatusLabel(member) + if (member.vip) " · VIP" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (member.isActive) comic.blue else comic.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (member.isActive) {
                        ComicButton(
                            onClick = onNewThread,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Nuevo hilo")
                        }
                    } else {
                        ComicOutlinedButton(
                            onClick = onOpenWeb,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Abrir la web")
                        }
                    }
                    ComicOutlinedButton(
                        onClick = onLogout,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cerrar sesión")
                    }
                }
            }
        }

        if (state.error != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = comic.danger,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
                TextButton(onClick = onRefresh) { Text("Reintentar") }
            }
        }

        if (!member.isActive) {
            Text(
                text = when (member.status) {
                    "pending" -> "Tu cuenta del portfolio está pendiente de aprobación. Cuando el " +
                        "admin la apruebe podrás ver y escribir en el foro ListApp desde aquí."
                    "banned" -> "Tu cuenta del portfolio está baneada y no puede participar en el foro."
                    else -> "Tu cuenta del portfolio no tiene acceso al foro."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = comic.ink
            )
            return
        }

        if (state.loading) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Actualizando hilos…",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
        }

        if (state.threads.isEmpty() && !state.loading) {
            CenteredMessage(
                "Aún no hay hilos publicados en ListApp. ¡Abre el primero!",
                showProgress = false
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.threads, key = { it.slug }) { thread ->
                    ThreadCard(thread = thread, onClick = { onOpenThread(thread) })
                }
            }
        }
    }
}

@Composable
private fun ThreadCard(
    thread: PortfolioThread,
    onClick: () -> Unit
) {
    val comic = LocalComicColors.current
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .comicShadow(comic.ink, RoundedCornerShape(20.dp), 4.dp, 4.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(2.5.dp, comic.ink),
        colors = CardDefaults.cardColors(containerColor = comic.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = thread.title.ifBlank { "Hilo sin título" },
                    style = MaterialTheme.typography.titleMedium,
                    color = comic.ink,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (thread.pinned) Pill("Fijado")
                if (thread.closed) Pill("Cerrado")
                val date = formatDate(thread.publishedAtMillis ?: thread.createdAtMillis)
                Text(
                    text = "${thread.authorName}${if (date.isNotBlank()) " · $date" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
            if (thread.excerpt.isNotBlank()) {
                Text(
                    text = thread.excerpt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = comic.ink.copy(alpha = 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (thread.tags.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    thread.tags.forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = comic.blue,
                            modifier = Modifier
                                .background(comic.blue.copy(alpha = 0.12f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Pill(text: String) {
    val comic = LocalComicColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = comic.ink,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .background(comic.yellow, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

@Composable
private fun CenteredMessage(text: String, showProgress: Boolean) {
    val comic = LocalComicColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (showProgress) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = comic.ink.copy(alpha = 0.75f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThreadDetailScreen(
    thread: PortfolioThread,
    viewModel: PortfolioViewModel,
    onBack: () -> Unit
) {
    val comic = LocalComicColors.current
    val scope = rememberCoroutineScope()
    var comments by remember(thread.slug) { mutableStateOf<List<PortfolioComment>?>(null) }
    var loadError by remember(thread.slug) { mutableStateOf<String?>(null) }
    var reply by remember(thread.slug) { mutableStateOf("") }
    var sending by remember(thread.slug) { mutableStateOf(false) }
    var actionError by remember(thread.slug) { mutableStateOf<String?>(null) }

    suspend fun reloadComments() {
        try {
            comments = viewModel.listComments(thread.slug)
            loadError = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            loadError = e.message ?: "No se pudieron cargar las respuestas."
            if (comments == null) comments = emptyList()
        }
    }

    LaunchedEffect(thread.slug) { reloadComments() }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = { Text("Hilo del foro", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver al foro ListApp"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = comic.yellow,
                    titleContentColor = comic.onColor(comic.yellow),
                    navigationIconContentColor = comic.onColor(comic.yellow)
                )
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
            Text(
                text = thread.title.ifBlank { "Hilo sin título" },
                style = MaterialTheme.typography.headlineMedium,
                color = comic.ink,
                fontWeight = FontWeight.Bold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (thread.pinned) Pill("Fijado")
                if (thread.closed) Pill("Cerrado")
                val date = formatDate(thread.publishedAtMillis ?: thread.createdAtMillis)
                Text(
                    text = "${thread.authorName}${if (date.isNotBlank()) " · $date" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
            if (thread.tags.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    thread.tags.forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = comic.blue,
                            modifier = Modifier
                                .background(comic.blue.copy(alpha = 0.12f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            if (thread.content.isNotBlank()) {
                MarkdownText(markdown = thread.content, modifier = Modifier.fillMaxWidth())
            } else {
                Text(
                    "Este hilo no tiene contenido.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = comic.muted
                )
            }
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(comic.ink.copy(alpha = 0.12f))
            )
            Text(
                text = "Respuestas (${comments?.size ?: 0})",
                style = MaterialTheme.typography.titleMedium,
                color = comic.ink,
                fontWeight = FontWeight.Bold
            )
            val visibleComments = comments
            if (visibleComments == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Cargando respuestas…", style = MaterialTheme.typography.bodySmall)
                }
            } else if (visibleComments.isEmpty() && loadError == null) {
                Text(
                    "Todavía no hay respuestas. ¡Anímate a contestar!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = comic.muted
                )
            } else {
                visibleComments.forEach { comment ->
                    CommentCard(comment)
                }
            }
            loadError?.let { message ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.danger,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    TextButton(onClick = { scope.launch { reloadComments() } }) {
                        Text("Reintentar")
                    }
                }
            }

            if (!thread.closed) {
                OutlinedTextField(
                    value = reply,
                    onValueChange = { if (it.length <= 2000) reply = it },
                    label = { Text("Escribe una respuesta") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    trailingIcon = {
                        DictationButton(
                            currentText = reply,
                            onTextChange = { reply = it.take(2000) },
                            fieldDescription = "Respuesta del hilo"
                        )
                    }
                )
                actionError?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.danger,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
                ComicButton(
                    onClick = {
                        val text = reply.trim()
                        if (text.isEmpty() || sending) return@ComicButton
                        sending = true
                        actionError = null
                        scope.launch {
                            try {
                                viewModel.addComment(thread.slug, text)
                                reply = ""
                                reloadComments()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                actionError = e.message ?: "No se pudo enviar la respuesta."
                            } finally {
                                sending = false
                            }
                        }
                    },
                    enabled = !sending && reply.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (sending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = comic.paper
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (sending) "Enviando…" else "Enviar respuesta")
                }
            } else {
                Text(
                    "Este hilo está cerrado; solo el admin puede responder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CommentCard(comment: PortfolioComment) {
    val comic = LocalComicColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, comic.ink.copy(alpha = 0.25f)),
        colors = CardDefaults.cardColors(containerColor = comic.card)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = comment.authorName,
                    style = MaterialTheme.typography.labelLarge,
                    color = comic.ink,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                val date = formatDate(comment.createdAtMillis)
                if (date.isNotBlank()) {
                    Text(
                        text = date,
                        style = MaterialTheme.typography.labelSmall,
                        color = comic.muted
                    )
                }
            }
            LinkifiedText(
                text = comment.content,
                style = MaterialTheme.typography.bodyMedium,
                color = comic.ink
            )
        }
    }
}

@Composable
private fun NewThreadDialog(
    viewModel: PortfolioViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    ComicAlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        title = { Text("Nuevo hilo en ListApp", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 150) title = it },
                    label = { Text("Título") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Etiquetas (separadas por comas)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { if (it.length <= 50000) content = it },
                    label = { Text("Contenido (Markdown)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 6,
                    trailingIcon = {
                        DictationButton(
                            currentText = content,
                            onTextChange = { content = it.take(50000) },
                            fieldDescription = "Contenido del hilo"
                        )
                    }
                )
                Text(
                    text = "Los hilos nuevos pasan por revisión antes de publicarse en la web.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
                error?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.danger,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
        },
        confirmButton = {
            ComicButton(
                onClick = {
                    if (submitting) return@ComicButton
                    submitting = true
                    error = null
                    scope.launch {
                        try {
                            viewModel.createThread(
                                title = title.trim(),
                                content = content.trim(),
                                tags = tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                            )
                            Toast.makeText(
                                context,
                                "Hilo enviado. Queda pendiente de revisión hasta que lo aprueben en la web.",
                                Toast.LENGTH_LONG
                            ).show()
                            onDismiss()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            error = e.message ?: "No se pudo publicar el hilo."
                            submitting = false
                        }
                    }
                },
                enabled = !submitting && title.isNotBlank() && content.isNotBlank()
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (submitting) "Publicando…" else "Publicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting) { Text("Cancelar") }
        }
    )
}

private fun memberStatusLabel(member: PortfolioMember): String = when {
    member.isAdmin -> "Administrador"
    member.status == "active" -> "Aprobado"
    member.status == "pending" -> "Pendiente de aprobación"
    member.status == "banned" -> "Baneado"
    else -> member.status
}

private fun formatDate(millis: Long?): String {
    if (millis == null || millis <= 0L) return ""
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(millis))
}

private fun openBrowser(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
        Toast.makeText(context, "No se pudo abrir el navegador", Toast.LENGTH_SHORT).show()
    }
}
