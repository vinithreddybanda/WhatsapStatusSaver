package com.vinithreddybanda.statussaver.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StatusRepository(private val context: Context) {
    suspend fun scan(treeUris: Set<String>): List<StatusMedia> = withContext(Dispatchers.IO) {
        val found = linkedMapOf<String, StatusMedia>()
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
                folder.listFiles().forEach { file ->
                    if (!file.isFile || file.name == null) return@forEach
                    val mime = file.type ?: mimeFromName(file.name!!)
                    if (!mime.startsWith("image/") && !mime.startsWith("video/")) return@forEach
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
        found.values.sortedByDescending { it.modifiedAt }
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

    private fun mimeFromName(name: String): String {
        return when (name.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "mp4", "m4v" -> "video/mp4"
            "3gp" -> "video/3gpp"
            "mkv" -> "video/x-matroska"
            else -> "application/octet-stream"
        }
    }
}
