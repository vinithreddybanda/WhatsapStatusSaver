package com.vinithreddybanda.statussaver.data

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.FileObserver
import android.os.storage.StorageManager
import android.net.Uri
import java.io.Closeable
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Finds WhatsApp status folders on mounted shared-storage volumes.
 *
 * MANAGE_EXTERNAL_STORAGE is intentional for this local-first status viewer:
 * the hidden .Statuses folders are not reliably exposed through MediaStore.
 */
@Suppress("DEPRECATION")
private fun createStatusFileObserver(
    directory: File,
    mask: Int,
    eventHandler: (Int, String?) -> Unit,
): FileObserver = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
    object : FileObserver(directory, mask) {
        override fun onEvent(event: Int, path: String?) = eventHandler(event, path)
    }
} else {
    object : FileObserver(directory.absolutePath, mask) {
        override fun onEvent(event: Int, path: String?) = eventHandler(event, path)
    }
}

class StatusRepository(private val context: Context) {
    private fun storageRoots(): List<File> = buildList {
        add(Environment.getExternalStorageDirectory())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
            storageManager?.storageVolumes.orEmpty().forEach { volume ->
                volume.directory?.let(::add)
            }
        }

        // Keep this fallback for API 26–29 and OEMs that expose app-specific
        // external directories even when StorageVolume.directory is unavailable.
        val appSpecificDirs = runCatching {
            context.getExternalFilesDirs(null).filterNotNull()
        }.getOrDefault(emptyList())

        appSpecificDirs.forEach { appSpecificDir ->
            val androidDirectory = generateSequence(runCatching {
                appSpecificDir.canonicalFile
            }.getOrNull()) { it.parentFile }
                .firstOrNull { it.name.equals("Android", ignoreCase = true) }

            androidDirectory?.parentFile?.let(::add)
        }
    }.mapNotNull { root ->
        runCatching { root.canonicalFile }.getOrNull()?.takeIf { it.isDirectory }
    }.distinctBy { it.absolutePath }

    private fun statusDirectories(root: File): List<File> = buildList {
        val androidMedia = File(root, "Android/media")
        val packages = runCatching { androidMedia.listFiles().orEmpty() }
            .getOrDefault(emptyArray())
        packages.asSequence()
            .filter { it.isDirectory }
            .forEach { packageDirectory ->
                listOf("WhatsApp", "WhatsApp Business").forEach { appDirectory ->
                    add(File(packageDirectory, "$appDirectory/Media/.Statuses"))
                }

                // Some OEM/clone builds omit the extra WhatsApp-named directory.
                add(File(packageDirectory, "Media/.Statuses"))
            }

        add(File(root, "WhatsApp/Media/.Statuses"))
        add(File(root, "WhatsApp Business/Media/.Statuses"))
    }.filter { it.isDirectory }

    private fun allStatusDirectories(): List<File> =
        storageRoots()
            .flatMap(::statusDirectories)
            .mapNotNull { runCatching { it.canonicalFile }.getOrNull() }
            .distinctBy { it.absolutePath }

    suspend fun scan(): List<StatusMedia> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            return@withContext emptyList()
        }

        allStatusDirectories()
            .asSequence()
            .flatMap { directory -> runCatching { directory.listFiles().orEmpty().asSequence() }.getOrDefault(emptySequence()) }
            .filter { it.isFile && it.extension.lowercase() in SUPPORTED_EXTENSIONS }
            .mapNotNull { file ->
                runCatching {
                    val canonical = file.canonicalFile
                    val mime = when (canonical.extension.lowercase()) {
                        "jpg", "jpeg" -> "image/jpeg"
                        "png" -> "image/png"
                        "webp" -> "image/webp"
                        "gif" -> "image/gif"
                        "heic", "heif" -> "image/heic"
                        "avif" -> "image/avif"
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

    /**
     * Watches directory trees only (never file contents) under Android/media and the two
     * legacy WhatsApp roots. Newly created clone-package directories are attached dynamically.
     */
    fun watch(onChanged: () -> Unit): Closeable {
        val observers = LinkedHashMap<String, FileObserver>()
        val lock = Any()
        val mask = FileObserver.CREATE or FileObserver.CLOSE_WRITE or
            FileObserver.DELETE or FileObserver.MOVED_FROM or
            FileObserver.MOVED_TO or FileObserver.ATTRIB
        val maxDepth = 4

        fun observeTree(directory: File, depth: Int) {
            if (depth > maxDepth || !directory.isDirectory) return
            val path = runCatching { directory.canonicalPath }.getOrNull() ?: return

            synchronized(lock) {
                if (observers.containsKey(path)) return
                val observer = createStatusFileObserver(directory, mask) { event, relativePath ->
                    if (event and mask == 0 && relativePath != null) return@createStatusFileObserver

                    val changed = relativePath?.let { File(path, it) }
                    if (changed != null && (event and (FileObserver.CREATE or FileObserver.MOVED_TO)) != 0 && changed.isDirectory) {
                        observeTree(changed, depth + 1)
                    }
                    onChanged()
                }
                observers[path] = observer
                runCatching { observer.startWatching() }
                    .onFailure { observers.remove(path) }
            }

            if (depth < maxDepth) {
                runCatching { directory.listFiles().orEmpty() }
                    .getOrDefault(emptyArray())
                    .asSequence()
                    .filter { it.isDirectory }
                    .forEach { observeTree(it, depth + 1) }
            }
        }

        storageRoots().forEach { root ->
            observeTree(File(root, "Android/media"), 0)
            observeTree(File(root, "WhatsApp"), 0)
            observeTree(File(root, "WhatsApp Business"), 0)
        }

        return Closeable {
            val active = synchronized(lock) {
                observers.values.toList().also { observers.clear() }
            }
            active.forEach { runCatching { it.stopWatching() } }
        }
    }

    private companion object {
        val SUPPORTED_EXTENSIONS = setOf(
            "jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "avif",
            "mp4", "m4v", "3gp", "webm",
        )
    }
}
