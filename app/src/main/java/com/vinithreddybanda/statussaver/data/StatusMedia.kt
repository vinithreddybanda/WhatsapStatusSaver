package com.vinithreddybanda.statussaver.data

import android.net.Uri

data class StatusMedia(
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val modifiedAt: Long,
    val size: Long,
) {
    val isVideo: Boolean get() = mimeType.startsWith("video/")
}
