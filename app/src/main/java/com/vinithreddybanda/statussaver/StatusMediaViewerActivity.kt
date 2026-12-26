package com.vinithreddybanda.statussaver

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vinithreddybanda.statussaver.data.MediaActions
import com.vinithreddybanda.statussaver.data.StatusMedia
import java.text.DateFormat
import java.util.Date
import ui.feice.mochi.basic.MochiSheet
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.rememberSaveableMochiSheetState
import ui.feice.mochi.theme.MochiGlass
import ui.feice.mochi.theme.MochiGlassStyle
import ui.feice.mochi.theme.MochiMaterials
import ui.feice.mochi.theme.MochiScrollEdge
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.MochiTopBarStyle
import ui.feice.mochi.theme.emphasized
import ui.feice.mochi.ios.MochiIosTheme
import ui.feice.mochi.utils.mochiEnableEdgeToEdge

/**
 * A separate, full-window media surface. Keeping the viewer outside the gallery
 * navigation composition prevents a player from being disposed with a tab/page
 * transition and mirrors the dedicated-player entry point used by mature players.
 */
class StatusMediaViewerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        mochiEnableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val initial = mediaFromIntent(intent) ?: run {
            finish()
            return
        }

        setContent {
            val frosted = remember { MochiGlass(style = MochiGlassStyle.Frosted) }
            MochiIosTheme(
                isDark = if (preferencesHasDarkOverride()) getSharedPreferences("status_saver", Context.MODE_PRIVATE).getBoolean("dark_mode", false) else isSystemInDarkTheme(),
                pureBlackDark = true,
                glass = true,
                blur = true,
                glassMaterial = frosted,
                materials = MochiMaterials(
                    bar = null,
                    scrollEdge = MochiScrollEdge.of(MochiTopBarStyle.GradientBlur),
                    control = frosted,
                    menu = frosted,
                    alert = frosted,
                    sheet = frosted,
                ),
                textStyles = geistTextStyles(),
            ) {
                var active by remember { mutableStateOf(initial) }
                var queue by remember { mutableStateOf(listOf(initial)) }
                val preferences = remember {
                    getSharedPreferences("status_saver", Context.MODE_PRIVATE)
                }
                var savedUris by remember {
                    mutableStateOf(
                        preferences.getStringSet("saved_media", emptySet())?.toSet() ?: emptySet(),
                    )
                }
                val infoSheet = rememberSaveableMochiSheetState()

                queue = remember { mediaQueueFromIntent(intent, initial) }

                val currentIndex = queue.indexOfFirst { it.uri == active.uri }.coerceAtLeast(0)
                MediaDetailPage(
                    media = active,
                    onBack = ::finish,
                    onNext = { delta ->
                        queue.getOrNull((currentIndex + delta).coerceIn(0, queue.lastIndex))
                            ?.let { active = it }
                    },
                    onDownload = {
                        runCatching {
                            val destination = preferences.getString("save_folder", null)
                            if (destination != null) {
                                MediaActions.saveToTree(this@StatusMediaViewerActivity, active, Uri.parse(destination))
                            } else {
                                MediaActions.saveToGallery(this@StatusMediaViewerActivity, active)
                            }
                        }.onSuccess {
                            Toast.makeText(this@StatusMediaViewerActivity, "Saved", Toast.LENGTH_SHORT).show()
                        }.onFailure {
                            Toast.makeText(this@StatusMediaViewerActivity, "Could not save this status", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onShare = {
                        runCatching { MediaActions.share(this@StatusMediaViewerActivity, active) }
                    },
                    onRepost = {
                        runCatching { MediaActions.share(this@StatusMediaViewerActivity, active, whatsappOnly = true) }
                    },
                    onInfo = { infoSheet.show() },
                    onSave = {
                        savedUris = if (active.uri.toString() in savedUris) {
                            savedUris - active.uri.toString()
                        } else {
                            savedUris + active.uri.toString()
                        }
                        preferences.edit().putStringSet("saved_media", savedUris).apply()
                    },
                    isSaved = active.uri.toString() in savedUris,
                )

                MochiSheet(state = infoSheet, onDismiss = {}) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 22.dp),
                    ) {
                        Text(active.name, style = MochiTheme.textStyles.titleLarge.emphasized())
                        Text(
                            DateFormat.getDateTimeInstance().format(Date(active.modifiedAt)),
                            style = MochiTheme.textStyles.bodyMedium,
                        )
                        Text(
                            "${formatViewerBytes(active.size)} · ${active.mimeType}",
                            style = MochiTheme.textStyles.footnote,
                        )
                    }
                }
            }
        }
    }


    private fun preferencesHasDarkOverride(): Boolean =
        getSharedPreferences("status_saver", Context.MODE_PRIVATE).contains("dark_mode")

    companion object {
        private const val EXTRA_URI = "status.viewer.uri"
        private const val EXTRA_NAME = "status.viewer.name"
        private const val EXTRA_MIME = "status.viewer.mime"
        private const val EXTRA_MODIFIED = "status.viewer.modified"
        private const val EXTRA_SIZE = "status.viewer.size"
        private const val EXTRA_QUEUE_URIS = "status.viewer.queue.uris"
        private const val EXTRA_QUEUE_NAMES = "status.viewer.queue.names"
        private const val EXTRA_QUEUE_MIMES = "status.viewer.queue.mimes"
        private const val EXTRA_QUEUE_MODIFIED = "status.viewer.queue.modified"
        private const val EXTRA_QUEUE_SIZES = "status.viewer.queue.sizes"

        fun intent(context: Context, media: StatusMedia, queue: List<StatusMedia>): Intent =
            Intent(context, StatusMediaViewerActivity::class.java).apply {
                putExtra(EXTRA_URI, media.uri.toString())
                putExtra(EXTRA_NAME, media.name)
                putExtra(EXTRA_MIME, media.mimeType)
                putExtra(EXTRA_MODIFIED, media.modifiedAt)
                putExtra(EXTRA_SIZE, media.size)
                putStringArrayListExtra(EXTRA_QUEUE_URIS, ArrayList(queue.map { it.uri.toString() }))
                putStringArrayListExtra(EXTRA_QUEUE_NAMES, ArrayList(queue.map { it.name }))
                putStringArrayListExtra(EXTRA_QUEUE_MIMES, ArrayList(queue.map { it.mimeType }))
                putExtra(EXTRA_QUEUE_MODIFIED, queue.map { it.modifiedAt }.toLongArray())
                putExtra(EXTRA_QUEUE_SIZES, queue.map { it.size }.toLongArray())
            }

        private fun mediaFromIntent(intent: Intent): StatusMedia? {
            val uri = intent.getStringExtra(EXTRA_URI)?.let(Uri::parse) ?: return null
            val name = intent.getStringExtra(EXTRA_NAME) ?: uri.lastPathSegment ?: "Media"
            return StatusMedia(
                uri = uri,
                name = name,
                mimeType = intent.getStringExtra(EXTRA_MIME) ?: mimeFor(name),
                modifiedAt = intent.getLongExtra(EXTRA_MODIFIED, 0L),
                size = intent.getLongExtra(EXTRA_SIZE, 0L),
            )
        }

        private fun mediaQueueFromIntent(intent: Intent, initial: StatusMedia): List<StatusMedia> {
            val uris = intent.getStringArrayListExtra(EXTRA_QUEUE_URIS).orEmpty()
            val names = intent.getStringArrayListExtra(EXTRA_QUEUE_NAMES).orEmpty()
            val mimes = intent.getStringArrayListExtra(EXTRA_QUEUE_MIMES).orEmpty()
            val modified = intent.getLongArrayExtra(EXTRA_QUEUE_MODIFIED) ?: longArrayOf()
            val sizes = intent.getLongArrayExtra(EXTRA_QUEUE_SIZES) ?: longArrayOf()
            val items = uris.mapIndexedNotNull { index, raw ->
                val uri = Uri.parse(raw)
                val name = names.getOrNull(index) ?: uri.lastPathSegment ?: "Media"
                StatusMedia(uri, name, mimes.getOrNull(index) ?: mimeFor(name), modified.getOrElse(index) { 0L }, sizes.getOrElse(index) { 0L })
            }
            return if (items.any { it.uri == initial.uri }) items else listOf(initial) + items
        }

        private fun mimeFor(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "mp4", "m4v" -> "video/mp4"
            "3gp" -> "video/3gpp"
            "webm" -> "video/webm"
            else -> "application/octet-stream"
        }
    }
}

private fun formatViewerBytes(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    else -> String.format("%.1f MB", bytes / (1024f * 1024f))
}
