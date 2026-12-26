package com.vinithreddybanda.statussaver

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiLucideIcon
import ui.feice.mochi.basic.MochiSlider
import ui.feice.mochi.basic.Text
import com.vinithreddybanda.statussaver.data.StatusMedia

@Composable
fun StatusVideoPlayer(media: StatusMedia) {
    val context = LocalContext.current
    val player = remember(media.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(media.uri))
            prepare()
        }
    }
    var playing by remember(media.uri) { mutableStateOf(false) }
    var duration by remember(media.uri) { mutableLongStateOf(0L) }
    var position by remember(media.uri) { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    LaunchedEffect(player) {
        while (true) {
            duration = player.duration.coerceAtLeast(0L)
            position = player.currentPosition.coerceAtLeast(0L)
            playing = player.isPlaying
            delay(250)
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                PlayerView(it).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    player = this@applyPlayer(player)
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { it.player = player },
        )
        if (controlsVisible) {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.42f)).padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                MochiSlider(
                    value = if (duration > 0) position.toFloat() / duration else 0f,
                    onValueChange = { fraction ->
                        if (duration > 0) player.seekTo((fraction * duration).toLong())
                    },
                    onValueChangeFinished = { position = player.currentPosition },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MochiButton(onClick = {
                        if (player.isPlaying) player.pause() else player.play()
                        playing = player.isPlaying
                    }) {
                        MochiLucideIcon(if (playing) "pause" else "play")
                    }
                    Spacer(Modifier.weight(1f))
                    Text("${timeLabel(position)} / ${timeLabel(duration)}")
                }
            }
        } else {
            MochiButton(
                onClick = { controlsVisible = true },
                modifier = Modifier.align(Alignment.Center),
            ) {
                MochiLucideIcon("play")
            }
        }
    }
}

private fun timeLabel(ms: Long): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

private fun PlayerView.applyPlayer(player: ExoPlayer): ExoPlayer = player
