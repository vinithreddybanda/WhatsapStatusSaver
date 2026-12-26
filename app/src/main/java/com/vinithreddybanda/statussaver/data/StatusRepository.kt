package com.vinithreddybanda.statussaver.data

import android.os.Build
import android.os.Environment
import android.os.FileObserver
import android.net.Uri
import java.io.Closeable
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads the single canonical WhatsApp status directory.
 * Uses the legacy path only when the modern Android/media path is absent.
 */
class StatusRepository {
    private val storageRoot = Environment.getExternalStorageDirectory()

    private val statusDirectory: File
        get() {
            val modern = File(storageRoot, "Android/media/com.whatsapp/WhatsApp/Media/.Statuses")
            return if (modern.isDirectory) modern
            else File(storageRoot, "WhatsApp/Media/.Statuses")
        }

    suspend fun scan(): List<StatusMedia> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            return@withContext emptyList()
        }

        val directory = statusDirectory
        val files = runCatching { directory.listFiles() }.getOrNull().orEmpty()
        files.asSequence()
            .filter { it.isFile && it.extension.lowercase() in SUPPORTED_EXTENSIONS }
            .mapNotNull { file ->
                runCatching {
                    val canonical = file.canonicalFile
                    val mime = when (canonical.extension.lowercase()) {
                        "jpg", "jpeg" -> "image/jpeg"
                        "png" -> "image/png"
                        "webp" -> "image/webp"
                        "gif" -> "image/gif"
                        "mp4", "m4v" -> "video/mp4"
                        "3gp" -> "video/3gpp"
                        "webm" -> "video/webm"
                        else -> return@runCatching null
                    }
                    StatusMedia(
                        uri = Uri.fromFile(canonical),
                        name = canonical.name,
                        mimeType = mime,
                        modifiedAt = canonical.lastModified(),
                        size = canonical.length(),
                    )
                }.getOrNull()
            }
            .distinctBy { it.uri.normalizeScheme().toString() }
            .sortedByDescending(StatusMedia::modifiedAt)
            .toList()
    }

    fun watch(onChanged: () -> Unit): Closeable {
        val directory = statusDirectory
        val parent = directory.parentFile
        val observers = ArrayList<FileObserver>(2)
        val mask = FileObserver.CREATE or FileObserver.CLOSE_WRITE or
            FileObserver.DELETE or FileObserver.MOVED_FROM or
            FileObserver.MOVED_TO or FileObserver.ATTRIB

        listOfNotNull(parent, directory).distinctBy { it.absolutePath }.forEach { target ->
            if (target.isDirectory) {
                runCatching {
                    object : FileObserver(target.absolutePath, mask) {
                        override fun onEvent(event: Int, path: String?) {
                            if (path != null && (event and mask) != 0) onChanged()
                        }
                    }.also {
                        it.startWatching()
                        observers += it
                    }
                }
            }
        }
        return Closeable { observers.forEach { runCatching { it.stopWatching() } } }
    }

    private companion object {
        val SUPPORTED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "mp4", "m4v", "3gp", "webm")
    }
}
