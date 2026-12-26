package com.vinithreddybanda.statussaver.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import java.io.File

object MediaActions {

    private fun copyMedia(context: Context, source: Uri, destination: Uri) {
        val resolver = context.contentResolver
        val input = resolver.openInputStream(source)
            ?: throw IllegalStateException("Unable to read source media")
        input.use { sourceStream ->
            val output = resolver.openOutputStream(destination, "w")
                ?: throw IllegalStateException("Unable to open destination media")
            output.use { destinationStream ->
                sourceStream.copyTo(destinationStream)
            }
        }
    }
    fun saveToTree(context: Context, media: StatusMedia, treeUri: Uri): Uri? {
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return null
        val destination = root.createFile(media.mimeType, media.name) ?: return null
        return try {
            copyMedia(context, media.uri, destination.uri)
            destination.uri
        } catch (error: Exception) {
            destination.delete()
            throw error
        }
    }

    fun share(context: Context, media: StatusMedia, whatsappOnly: Boolean = false) {
        val shareUri = shareableUri(context, media.uri)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = media.mimeType
            putExtra(Intent.EXTRA_STREAM, shareUri)
            clipData = android.content.ClipData.newUri(context.contentResolver, media.name, shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (whatsappOnly) setPackage("com.whatsapp")
        }
        try {
            context.startActivity(if (whatsappOnly) intent else Intent.createChooser(intent, "Share status"))
        } catch (_: Exception) {
            if (whatsappOnly) {
                val business = Intent(intent).setPackage("com.whatsapp.w4b")
                try {
                    context.startActivity(business)
                } catch (_: Exception) {
                    context.startActivity(
                        Intent.createChooser(Intent(intent).apply { setPackage(null) }, "Share status"),
                    )
                }
            }
        }
    }

    private fun shareableUri(context: Context, uri: Uri): Uri {
        if (uri.scheme != "file") return uri
        val filePath = uri.path ?: throw IllegalArgumentException("Missing media file path")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            File(filePath),
        )
    }

    fun saveToGallery(context: Context, media: StatusMedia): Uri? {
        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (media.isVideo) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
        } else if (media.isVideo) {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, media.name)
            put(MediaStore.MediaColumns.MIME_TYPE, media.mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DCIM + "/Status Saver")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val destination = resolver.insert(collection, values) ?: return null
        return try {
            copyMedia(context, media.uri, destination)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                resolver.update(destination, ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }, null, null)
            }
            destination
        } catch (error: Exception) {
            resolver.delete(destination, null, null)
            throw error
        }
    }
}
