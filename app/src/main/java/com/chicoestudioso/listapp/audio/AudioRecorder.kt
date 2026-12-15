package com.chicoestudioso.listapp.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.chicoestudioso.listapp.data.NoteFileStore
import java.io.File

/** Grabador de audio sencillo que guarda un .m4a en el almacenamiento interno de la app. */
class AudioRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    fun start(): File? {
        if (recorder != null) return outputFile
        val output = NoteFileStore.createAudioFile(context)
        return runCatching {
            val rec = newRecorder()
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioSamplingRate(44100)
            rec.setAudioEncodingBitRate(128_000)
            rec.setOutputFile(output.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            outputFile = output
            output
        }.getOrElse {
            runCatching { output.delete() }
            null
        }
    }

    fun stop(): File? {
        val rec = recorder ?: return null
        recorder = null
        val output = outputFile
        outputFile = null
        return runCatching {
            rec.stop()
            rec.release()
            output
        }.getOrElse {
            runCatching { rec.release() }
            output?.let { file -> runCatching { file.delete() } }
            null
        }
    }

    fun cancel() {
        val rec = recorder
        recorder = null
        val output = outputFile
        outputFile = null
        if (rec != null) {
            runCatching { rec.stop() }
            runCatching { rec.release() }
        }
        output?.let { file -> runCatching { file.delete() } }
    }

    @Suppress("DEPRECATION")
    private fun newRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }
}
