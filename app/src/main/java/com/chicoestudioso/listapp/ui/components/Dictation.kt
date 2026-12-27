package com.chicoestudioso.listapp.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.data.DictationLanguage
import com.chicoestudioso.listapp.data.DictationVocabulary
import java.util.Locale

/**
 * Micrófono reutilizable para cualquier campo de texto.
 *
 * Colócalo como `trailingIcon` del `OutlinedTextField` correspondiente: inicia el
 * reconocedor del sistema en la propia app, va mostrando el texto provisional en el
 * campo y mantiene la escucha abierta durante pausas naturales (hasta 15 segundos de
 * silencio) antes de finalizar.
 */
@Composable
fun DictationButton(
    currentText: String,
    onTextChange: (String) -> Unit,
    fieldDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val context = LocalContext.current
    var isListening by remember { mutableStateOf(false) }
    val latestText by rememberUpdatedState(currentText)
    val latestOnTextChange by rememberUpdatedState(onTextChange)
    val controller = remember(context) { DictationController(context.applicationContext) }

    DisposableEffect(controller) {
        onDispose { controller.destroy() }
    }

    fun beginRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Toast.makeText(
                context,
                "No hay servicio de reconocimiento de voz disponible en este dispositivo",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        controller.start(
            initialText = latestText,
            onTextChange = { latestOnTextChange(it) },
            onStateChange = { isListening = it },
            onError = { message ->
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginRecognition()
        } else {
            Toast.makeText(
                context,
                "Sin permiso de micrófono no se puede dictar texto",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val label = if (isListening) {
        "Detener dictado en $fieldDescription"
    } else {
        "Dictar texto en $fieldDescription"
    }

    IconButton(
        onClick = {
            if (isListening) {
                controller.stop()
            } else {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    beginRecognition()
                } else {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        },
        enabled = enabled,
        modifier = modifier
            .size(48.dp)
            .semantics { contentDescription = label }
    ) {
        Text(
            text = if (isListening) "⏹️" else "🎙️",
            fontSize = 20.sp
        )
    }
}

private class DictationController(private val context: Context) {

    private companion object {
        const val SILENCE_TIMEOUT_MS = 15_000L
        const val MIN_SPEECH_LENGTH_MS = 15_000L
        const val POSSIBLY_COMPLETE_SILENCE_MS = 12_000L
        const val COMPLETE_SILENCE_MS = 15_000L
        const val RESTART_DELAY_MS = 200L
        const val BUSY_RETRY_DELAY_MS = 400L
        const val STOP_FINISH_TIMEOUT_MS = 1_500L
        const val MAX_BUSY_RETRIES = 3
    }

    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var committedText: String = ""
    private var latestPartial: String = ""
    private var active: Boolean = false
    private var userStopped: Boolean = false
    private var hasHeardAnySpeech: Boolean = false
    private var restartScheduled: Boolean = false
    private var silenceDeadlineMs: Long = 0L
    private var busyRetries: Int = 0
    private var onTextChange: ((String) -> Unit)? = null
    private var onStateChange: ((Boolean) -> Unit)? = null
    private var onError: ((String) -> Unit)? = null

    private val silenceTimeoutRunnable: Runnable = object : Runnable {
        override fun run() {
            if (!active) return
            val remaining = remainingSilenceMs()
            if (remaining > 0L) {
                handler.postDelayed(this, remaining)
                return
            }
            commitPendingPartial()
            finishSession(showNoSpeechError = !hasHeardAnySpeech)
        }
    }

    private val stopTimeoutRunnable = Runnable {
        if (!active) return@Runnable
        commitPendingPartial()
        finishSession(showNoSpeechError = false)
    }

    private val restartRunnable = Runnable {
        restartScheduled = false
        if (!active || userStopped) return@Runnable
        if (remainingSilenceMs() <= 0L) {
            commitPendingPartial()
            finishSession(showNoSpeechError = !hasHeardAnySpeech)
            return@Runnable
        }
        startListeningInternal()
    }

    fun start(
        initialText: String,
        onTextChange: (String) -> Unit,
        onStateChange: (Boolean) -> Unit,
        onError: (String) -> Unit
    ) {
        if (active) return
        committedText = initialText
        latestPartial = ""
        userStopped = false
        hasHeardAnySpeech = false
        restartScheduled = false
        busyRetries = 0
        this.onTextChange = onTextChange
        this.onStateChange = onStateChange
        this.onError = onError
        active = true
        onStateChange(true)
        resetSilenceTimer()
        startListeningInternal()
    }

    fun stop() {
        if (!active) return
        userStopped = true
        handler.removeCallbacks(silenceTimeoutRunnable)
        if (restartScheduled) {
            handler.removeCallbacks(restartRunnable)
            restartScheduled = false
            commitPendingPartial()
            finishSession(showNoSpeechError = false)
            return
        }
        handler.removeCallbacks(stopTimeoutRunnable)
        handler.postDelayed(stopTimeoutRunnable, STOP_FINISH_TIMEOUT_MS)
        runCatching { recognizer?.stopListening() }
    }

    fun destroy() {
        active = false
        userStopped = false
        restartScheduled = false
        busyRetries = 0
        handler.removeCallbacks(silenceTimeoutRunnable)
        handler.removeCallbacks(restartRunnable)
        handler.removeCallbacks(stopTimeoutRunnable)
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
        onTextChange = null
        onStateChange = null
        onError = null
    }

    private fun startListeningInternal() {
        val speechRecognizer = recognizer ?: runCatching {
            SpeechRecognizer.createSpeechRecognizer(context).also {
                it.setRecognitionListener(listener)
                recognizer = it
            }
        }.getOrNull()
        if (speechRecognizer == null) {
            val callback = onError
            finishSession(showNoSpeechError = false)
            callback?.invoke("No se pudo iniciar el reconocimiento de voz")
            return
        }
        runCatching {
            speechRecognizer.startListening(buildDictationIntent(context))
        }.onFailure { error ->
            val callback = onError
            finishSession(showNoSpeechError = false)
            callback?.invoke("No se pudo iniciar el dictado: ${error.message ?: "error desconocido"}")
        }
    }

    private fun remainingSilenceMs(): Long = silenceDeadlineMs - SystemClock.elapsedRealtime()

    private fun resetSilenceTimer() {
        silenceDeadlineMs = SystemClock.elapsedRealtime() + SILENCE_TIMEOUT_MS
        handler.removeCallbacks(silenceTimeoutRunnable)
        handler.postDelayed(silenceTimeoutRunnable, SILENCE_TIMEOUT_MS)
    }

    private fun scheduleRestart(delayMs: Long) {
        if (restartScheduled || userStopped || !active) return
        if (remainingSilenceMs() <= 0L) {
            commitPendingPartial()
            finishSession(showNoSpeechError = !hasHeardAnySpeech)
            return
        }
        restartScheduled = true
        handler.removeCallbacks(restartRunnable)
        handler.postDelayed(restartRunnable, delayMs)
    }

    private fun commitPendingPartial() {
        val pending = latestPartial.trim()
        if (pending.isNotBlank()) {
            val corrected = DictationVocabulary.applyCorrections(
                pending,
                AppSettings.dictationVocabulary(context)
            )
            committedText = appendTo(committedText, corrected)
            latestPartial = ""
            hasHeardAnySpeech = true
            onTextChange?.invoke(committedText)
        }
    }

    private fun finishSession(showNoSpeechError: Boolean) {
        if (!active) return
        active = false
        userStopped = false
        restartScheduled = false
        busyRetries = 0
        handler.removeCallbacks(silenceTimeoutRunnable)
        handler.removeCallbacks(restartRunnable)
        handler.removeCallbacks(stopTimeoutRunnable)
        runCatching { recognizer?.cancel() }
        onTextChange?.invoke(committedText)
        onStateChange?.invoke(false)
        if (showNoSpeechError) {
            onError?.invoke(errorMessage(SpeechRecognizer.ERROR_SPEECH_TIMEOUT))
        }
    }

    private fun appendTo(base: String, text: String): String {
        if (base.isEmpty()) return text
        if (base.last().isWhitespace()) return base + text
        return "$base $text"
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            busyRetries = 0
        }

        override fun onBeginningOfSpeech() {
            if (active && !userStopped) {
                resetSilenceTimer()
            }
        }

        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            if (!active) return
            if (userStopped) {
                commitPendingPartial()
                finishSession(showNoSpeechError = false)
                return
            }
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    commitPendingPartial()
                    if (remainingSilenceMs() > 0L) {
                        scheduleRestart(RESTART_DELAY_MS)
                    } else {
                        finishSession(showNoSpeechError = !hasHeardAnySpeech)
                    }
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    if (busyRetries < MAX_BUSY_RETRIES && remainingSilenceMs() > 0L) {
                        busyRetries++
                        runCatching { recognizer?.cancel() }
                        scheduleRestart(BUSY_RETRY_DELAY_MS)
                    } else {
                        val callback = onError
                        commitPendingPartial()
                        finishSession(showNoSpeechError = false)
                        callback?.invoke(errorMessage(error))
                    }
                }
                else -> {
                    val callback = onError
                    commitPendingPartial()
                    finishSession(showNoSpeechError = false)
                    callback?.invoke(errorMessage(error))
                }
            }
        }

        override fun onResults(results: Bundle?) {
            if (!active) return
            busyRetries = 0
            val recognised = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
                .ifBlank { latestPartial }
            latestPartial = ""
            if (recognised.isNotBlank()) {
                val corrected = DictationVocabulary.applyCorrections(
                    recognised,
                    AppSettings.dictationVocabulary(context)
                )
                committedText = appendTo(committedText, corrected)
                hasHeardAnySpeech = true
                onTextChange?.invoke(committedText)
                if (!userStopped) {
                    resetSilenceTimer()
                }
            }
            if (userStopped || remainingSilenceMs() <= 0L) {
                finishSession(showNoSpeechError = !hasHeardAnySpeech && !userStopped)
            } else {
                scheduleRestart(RESTART_DELAY_MS)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!active) return
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotBlank()) {
                if (partial != latestPartial && !userStopped) {
                    resetSilenceTimer()
                }
                latestPartial = partial
                hasHeardAnySpeech = true
                onTextChange?.invoke(appendTo(committedText, partial))
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun errorMessage(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Error de audio al dictar"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Falta el permiso de micrófono"
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Sin conexión para el reconocimiento de voz"
        SpeechRecognizer.ERROR_NO_MATCH,
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No se ha entendido el dictado; inténtalo de nuevo"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "El reconocedor de voz está ocupado; prueba en un momento"
        SpeechRecognizer.ERROR_SERVER,
        SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> "El servicio de voz no responde"
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "El idioma elegido para dictar no está disponible"
        else -> "No se pudo completar el dictado"
    }

    @Suppress("InlinedApi")
    private fun buildDictationIntent(context: Context): Intent {
        val language = AppSettings.dictationLanguage(context)
        val systemTag = Locale.getDefault().toLanguageTag()
        val primaryTag = language.tag ?: systemTag
        val allowedLanguages = when (language) {
            DictationLanguage.AUTO -> {
                val tags = linkedSetOf(systemTag, "es-ES", "en-US")
                ArrayList(tags)
            }
            else -> arrayListOf(primaryTag)
        }
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, primaryTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, primaryTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Dictando…")
            // Permite pausas largas (12-15 s) sin cortar el dictado prematuramente.
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, MIN_SPEECH_LENGTH_MS)
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                POSSIBLY_COMPLETE_SILENCE_MS
            )
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                COMPLETE_SILENCE_MS
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                putStringArrayListExtra(
                    RecognizerIntent.EXTRA_BIASING_STRINGS,
                    ArrayList(DictationVocabulary.biasingStrings(context))
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                if (language == DictationLanguage.AUTO) {
                    putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_DETECTION, true)
                    putStringArrayListExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_DETECTION_ALLOWED_LANGUAGES,
                        allowedLanguages
                    )
                    putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH, true)
                    putStringArrayListExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES,
                        allowedLanguages
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_SWITCH_MAX_SWITCHES, 2)
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_SWITCH_INITIAL_ACTIVE_DURATION_TIME_MILLIS,
                        8000L
                    )
                }
            }
        }
    }
}
