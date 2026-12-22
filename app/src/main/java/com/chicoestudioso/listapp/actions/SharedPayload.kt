package com.chicoestudioso.listapp.actions

import android.net.Uri

/** Contenido recibido desde otra app mediante [android.content.Intent.ACTION_SEND]. */
sealed interface SharedPayload {
    data class Text(val text: String) : SharedPayload
    data class Image(val uri: Uri) : SharedPayload
}
