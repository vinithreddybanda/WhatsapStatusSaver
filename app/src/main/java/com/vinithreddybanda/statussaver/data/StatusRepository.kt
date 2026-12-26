package com.vinithreddybanda.statussaver.data

import android.os.Build
import android.os.Environment
import android.os.FileObserver
import java.io.Closeable
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads only WhatsApp's standard hidden status directories.
 * File observation keeps the gallery current without a manual folder picker
 * or a background service.
 */
class StatusRepository {
    private val storageRoot = Environment.getExternalStorageDirectory()

    private val statusDirectories: List<File> = listOf(
        File(storageRoot, "Android/media/com.whatsapp/WhatsApp/Media/.Statuses"),
        File(storageRoot, "WhatsApp/Media/.Statuses"),
        File(storageRoot, "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses"),
        File(storageRoot, "WhatsApp Business/Media/.Statuses"),
    )

    suspend fun scan(): List<StatusMedia> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            return@withContext emptyList()
        }

        val found = LinkedHashMap<String, StatusMedia>(96)
        statusDirectories.forEach { directory ->
            val files = runCatching { directory.listFiles() }.getOrNull() ?: return@forEach
            files.forEach { file ->
                if (!file.isFile || !file.isSupportedMedia) return@forEach
                val media = file.toStatusMedia()
                found.putIfAbsent(file.absolutePath, media)
            }
        }

        found.values.sortedByDescending(StatusMedia::modifiedAt)
    }

    /**
     * Watches the .Statuses directories and their Media parents. The parent
     * observer catches creation/replacement of a hidden status directory;
     * the directory observer catches individual media writes and deletes.
     */
    fun watch(onChanged: () -> Unit): Closeable {
        val observers = ArrayList<FileObserver>(statusDirectories.size * 2)
        val mask = FileObserver.CREATE or
            FileObserver.CLOSE_WRITE or
            FileObserver.DELETE or
            FileObserver.MOVED_FROM or
            FileObserver.MOVED_TO or
            FileObserver.ATTRIB

        val watchedPaths = HashSet<String>()
        statusDirectories.forEach { directory ->
            val targets = listOfNotNull(directory, directory.parentFile).distinct()
            targets.forEach targetLoop@{ target ->
                if (target.isDirectory && watchedPaths.add(target.absolutePath)) {
                    runCatching {
                        object : FileObserver(target.absolutePath, mask) {
                            override fun onEvent(event: Int, path: String?) {
                                if ((event and mask) != 0) onChanged()
                            }
                        }.also {
                            it.startWatching()
                            observers += it
                        }
                    }
                }
            }
        }

        return Closeable { observers.forEach { runCatching { it.stopWatching() } } }
    }

    private val File.isSupportedMedia: Boolean
        get() = extension.lowercase() in SUPPORTED_EXTENSIONS

    private fun File.toStatusMedia(): StatusMedia {
        val mime = when (extension.lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "mp4", "m4v" -> "video/mp4"
            "3gp" -> "video/3gpp"
            "webm" -> "video/webm"
            else -> "application/octet-stream"
        }
        return StatusMedia(
            uri = android.net.Uri.fromFile(this),
            name = name,
            mimeType = mime,
            modifiedAt = lastModified(),
            size = length(),
        )
    }

    private companion object {
        val SUPPORTED_EXTENSIONS = setOf(
            "jpg", "jpeg", "png", "webp", "gif",
            "mp4", "m4v", "3gp", "webm",
        )
    }
}
