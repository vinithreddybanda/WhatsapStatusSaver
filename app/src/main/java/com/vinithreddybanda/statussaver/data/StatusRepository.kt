package com.vinithreddybanda.statussaver.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Uses the same default WhatsApp and WhatsApp Business status paths as the original
 * master implementation. User-selected SAF trees remain available for cloned apps
 * and vendor-specific folder layouts.
 */
class StatusRepository(private val context: Context) {
    suspend fun scan(treeUris: Set<String>): List<StatusMedia> = withContext(Dispatchers.IO) {
        val found = linkedMapOf<String, StatusMedia>()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()) {
            val storageRoot = Environment.getExternalStorageDirectory()
            val knownStatusDirectories = listOf(
                File(storageRoot, "Android/media/com.whatsapp/WhatsApp/Media/.Statuses"),
                File(storageRoot, "WhatsApp/Media/.Statuses"),
                File(storageRoot, "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses"),
                File(storageRoot, "WhatsApp Business/Media/.Statuses"),
            )
            knownStatusDirectories.forEach { directory ->
                directory.listFiles()
                    ?.asSequence()
                    ?.filter { it.isFile && it.isSupportedMedia }
                    ?.forEach { file -> found[file.absolutePath] = file.toStatusMedia() }
            }
        }

        treeUris.forEach { raw ->
            val root = DocumentFile.fromTreeUri(context, Uri.parse(raw)) ?: return@forEach
            val statusFolders = linkedSetOf<DocumentFile>()
            if (root.name.equals(".Statuses", true)) {
                statusFolders += root
            } else {
                collectStatusFolders(root, statusFolders, depth = 0)
                if (statusFolders.isEmpty() && root.listFiles().any { it.isFile }) {
                    statusFolders += root
                }
            }

            statusFolders.forEach { folder ->
                folder.listFiles().forEach fileLoop@{ file ->
                    if (!file.isFile || file.name == null) return@fileLoop
                    val mime = file.type ?: mimeFromName(file.name!!)
                    if (!mime.startsWith("image/") && !mime.startsWith("video/")) return@fileLoop
                    found[file.uri.toString()] = StatusMedia(
                        uri = file.uri,
                        name = file.name ?: "Status",
                        mimeType = mime,
                        modifiedAt = file.lastModified(),
                        size = file.length(),
                    )
                }
            }
        }

        found.values
            .distinctBy { it.uri.toString() }
            .sortedByDescending { it.modifiedAt }
    }

    private fun collectStatusFolders(
        folder: DocumentFile,
        output: MutableSet<DocumentFile>,
        depth: Int,
    ) {
        if (depth > 3) return
        folder.listFiles().forEach { child ->
            if (!child.isDirectory) return@forEach
            val name = child.name.orEmpty()
            if (name.equals(".Statuses", true) || name.equals("Statuses", true)) {
                output += child
            } else if (depth < 3) {
                collectStatusFolders(child, output, depth + 1)
            }
        }
    }

    private val File.isSupportedMedia: Boolean
        get() = extension.lowercase() in setOf(
            "jpg", "jpeg", "png", "webp", "gif",
            "mp4", "m4v", "3gp", "webm", "mkv",
        )

    private fun File.toStatusMedia(): StatusMedia {
        val mime = mimeFromName(name)
        return StatusMedia(
            uri = Uri.fromFile(this),
            name = name,
            mimeType = mime,
            modifiedAt = lastModified(),
            size = length(),
        )
    }

    private fun mimeFromName(name: String): String {
        return when (name.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "mp4", "m4v" -> "video/mp4"
            "3gp" -> "video/3gpp"
            "webm" -> "video/webm"
            "mkv" -> "video/x-matroska"
            else -> "application/octet-stream"
        }
    }
}
