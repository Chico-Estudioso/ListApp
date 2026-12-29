package com.chicoestudioso.listapp.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.data.DictationLanguage
import com.chicoestudioso.listapp.data.DictationTextEdit
import com.chicoestudioso.listapp.data.DictationVocabulary
import java.util.Locale

/**
 * Campo de texto con micrófono integrado que inserta el dictado en la posición del
 * cursor o sustituye la selección actual, en lugar de añadir siempre al final.
 */
@Composable
fun DictationTextField(
    value: String,
    onValueChange: (String) -> Unit,
    fieldDescription: String,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    maxLength: Int? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    controller: DictationController? = null
) {
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestMaxLength by rememberUpdatedState(maxLength)
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(value, TextRange(value.length)))
    }
    val displayValue = if (fieldValue.text == value) {
        fieldValue
    } else {
        TextFieldValue(value, TextRange(value.length))
    }
    val updateValue: (TextFieldValue) -> Unit = { newValue ->
        val limit = latestMaxLength
        val constrained = if (limit != null && newValue.text.length > limit) {
            val text = newValue.text.take(limit)
            val start = newValue.selection.start.coerceIn(0, text.length)
            val end = newValue.selection.end.coerceIn(0, text.length)
            TextFieldValue(
                text = text,
                selection = TextRange(start, end),
                composition = null
            )
        } else {
            newValue
        }
        fieldValue = constrained
        latestOnValueChange(constrained.text)
    }

    OutlinedTextField(
        value = displayValue,
        onValueChange = updateValue,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        label = label,
        placeholder = placeholder,
        supportingText = supportingText,
        isError = isError,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        trailingIcon = {
            DictationButton(
                fieldValue = displayValue,
                onFieldValueChange = updateValue,
                fieldDescription = fieldDescription,
                enabled = enabled && !readOnly,
                controller = controller
            )
        }
    )
}

/**
 * Micrófono reutilizable para cualquier campo de texto.
 *
 * Colócalo como `trailingIcon` del `OutlinedTextField` correspondiente: inicia el
 * reconocedor del sistema en la propia app, va mostrando el texto provisional en el
 * campo y, al terminar, inserta el resultado corregido con el vocabulario de dictado
 * en la posición del cursor o sobre la selección actual.
 */
@Composable
fun DictationButton(
    fieldValue: TextFieldValue,
    onFieldValueChange: (TextFieldValue) -> Unit,
    fieldDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    controller: DictationController? = null
) {
    val context = LocalContext.current
    var isListening by remember { mutableStateOf(false) }
    val latestValue by rememberUpdatedState(fieldValue)
    val latestOnFieldValueChange by rememberUpdatedState(onFieldValueChange)
    val ownsController = controller == null
    val ctrl = controller ?: remember(context) { DictationController(context.applicationContext) }

    DisposableEffect(ctrl) {
        onDispose { if (ownsController) ctrl.destroy() }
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
        ctrl.start(
            initialValue = latestValue,
            onValueChange = { latestOnFieldValueChange(it) },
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
                ctrl.stop()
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

class DictationController(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null
    private var baseValue: TextFieldValue = TextFieldValue()
    private var insertionStart: Int = 0
    private var insertionEnd: Int = 0
    private var latestPartial: String = ""
    private var active: Boolean = false
    private var onValueChange: ((TextFieldValue) -> Unit)? = null
    private var onStateChange: ((Boolean) -> Unit)? = null
    private var onError: ((String) -> Unit)? = null

    fun start(
        initialValue: TextFieldValue,
        onValueChange: (TextFieldValue) -> Unit,
        onStateChange: (Boolean) -> Unit,
        onError: (String) -> Unit
    ) {
        if (active) return
        baseValue = initialValue
        val length = initialValue.text.length
        val selectionStart = minOf(initialValue.selection.start, initialValue.selection.end)
        val selectionEnd = maxOf(initialValue.selection.start, initialValue.selection.end)
        insertionStart = selectionStart.coerceIn(0, length)
        insertionEnd = selectionEnd.coerceIn(insertionStart, length)
        latestPartial = ""
        this.onValueChange = onValueChange
        this.onStateChange = onStateChange
        this.onError = onError
        val speechRecognizer = recognizer ?: runCatching {
            SpeechRecognizer.createSpeechRecognizer(context).also {
                it.setRecognitionListener(listener)
                recognizer = it
            }
        }.getOrNull()
        if (speechRecognizer == null) {
            onError("No se pudo iniciar el reconocimiento de voz")
            return
        }
        active = true
        onStateChange(true)
        runCatching {
            speechRecognizer.startListening(buildDictationIntent(context))
        }.onFailure { error ->
            active = false
            onStateChange(false)
            onError("No se pudo iniciar el dictado: ${error.message ?: "error desconocido"}")
        }
    }

    fun stop() {
        if (active) {
            runCatching { recognizer?.stopListening() }
        }
    }

    fun destroy() {
        active = false
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
        onValueChange = null
        onStateChange = null
        onError = null
    }

    /**
     * Reemplaza la selección guardada al iniciar el dictado por [text], añadiendo un
     * espacio de separación si hace falta para no pegar palabras con el texto vecino.
     */
    private fun replaceSelection(text: String): TextFieldValue {
        if (text.isBlank()) return baseValue
        val result = DictationTextEdit.insert(
            base = baseValue.text,
            selectionStart = insertionStart,
            selectionEnd = insertionEnd,
            spoken = text
        )
        return TextFieldValue(
            text = result.text,
            selection = TextRange(result.cursor)
        )
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            if (!active) return
            active = false
            onValueChange?.invoke(baseValue)
            onStateChange?.invoke(false)
            onError?.invoke(errorMessage(error))
        }

        override fun onResults(results: Bundle?) {
            if (!active) return
            active = false
            val recognised = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
                .ifBlank { latestPartial }
            val finalValue = if (recognised.isBlank()) {
                baseValue
            } else {
                val corrected = DictationVocabulary.applyCorrections(
                    recognised,
                    AppSettings.dictationVocabulary(context)
                )
                replaceSelection(corrected)
            }
            onValueChange?.invoke(finalValue)
            onStateChange?.invoke(false)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!active) return
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotBlank()) {
                latestPartial = partial
                onValueChange?.invoke(replaceSelection(partial))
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
            // Deja pausas naturales sin cortar la frase demasiado pronto.
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2600L)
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
