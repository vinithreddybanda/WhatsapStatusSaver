package com.vinithreddybanda.statussaver

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.vinithreddybanda.statussaver.data.StatusMedia
import kotlin.math.abs
import kotlinx.coroutines.delay
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiSlider
import ui.feice.mochi.basic.Text
import ui.feice.mochi.effect.glass.LocalMochiBackdrop
import ui.feice.mochi.effect.glass.MochiGlassCapsule
import ui.feice.mochi.effect.glass.mochiBackdropSource
import ui.feice.mochi.effect.glass.rememberMochiBackdrop
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.theme.MochiTheme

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
    var dragOriginX by remember { mutableFloatStateOf(0f) }
    var brightnessLevel by remember { mutableFloatStateOf(0.5f) }
    var volumeRemainder by remember { mutableFloatStateOf(0f) }
    val audio = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val backdrop = rememberMochiBackdrop()

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    LaunchedEffect(player) {
        while (true) {
            duration = player.duration.coerceAtLeast(0L)
            position = player.currentPosition.coerceAtLeast(0L)
            playing = player.isPlaying
            delay(200)
        }
    }

    LaunchedEffect(controlsVisible, playing) {
        if (controlsVisible && playing) {
            delay(3_200)
            controlsVisible = false
        }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .mochiBackdropSource(backdrop)
            .pointerInput(player) {
                detectTapGestures(onTap = { controlsVisible = !controlsVisible })
            }
            .pointerInput(player) {
                detectDragGestures(
                    onDragStart = { dragOriginX = it.x; volumeRemainder = 0f },
                    onDrag = { change, amount ->
                        change.consume()
                        if (abs(amount.x) > abs(amount.y)) {
                            if (duration > 0L) {
                                player.seekTo(
                                    (player.currentPosition + amount.x * 80f)
                                        .toLong().coerceIn(0L, duration),
                                )
                            }
                        } else if (dragOriginX < size.width / 2f) {
                            brightnessLevel = (brightnessLevel - amount.y / 700f).coerceIn(0.02f, 1f)
                            context.findActivity()?.let { activity ->
                                activity.window.attributes = activity.window.attributes.apply {
                                    screenBrightness = brightnessLevel
                                }
                            }
                        } else {
                            volumeRemainder += -amount.y / 55f
                            val step = volumeRemainder.toInt()
                            if (step != 0) {
                                val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                                audio.setStreamVolume(
                                    AudioManager.STREAM_MUSIC,
                                    (current + step).coerceIn(0, max),
                                    0,
                                )
                                volumeRemainder -= step
                            }
                        }
                        controlsVisible = true
                    },
                )
            },
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                PlayerView(it).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    this.player = player
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { it.player = player },
        )

        if (controlsVisible) {
            CompositionLocalProvider(LocalMochiBackdrop provides backdrop) {
                MochiGlassCapsule(
                    backdrop = backdrop,
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .fillMaxWidth(),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        MochiSlider(
                            value = if (duration > 0L) position.toFloat() / duration else 0f,
                            onValueChange = { fraction ->
                                if (duration > 0L) {
                                    player.seekTo((fraction * duration).toLong())
                                }
                            },
                            onValueChangeFinished = { position = player.currentPosition },
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MochiBarIconButton(
                                onClick = {
                                    if (player.isPlaying) player.pause() else player.play()
                                    playing = player.isPlaying
                                    controlsVisible = true
                                },
                            ) {
                                MochiLucideIcon(if (playing) "pause" else "play", tint = Color.White)
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                "${timeLabel(position)} / ${timeLabel(duration)}",
                                style = MochiTheme.textStyles.footnote,
                                color = Color.White.copy(alpha = 0.82f),
                            )
                        }
                    }
                }
            }
        } else if (!playing) {
            CompositionLocalProvider(LocalMochiBackdrop provides backdrop) {
                MochiGlassCapsule(
                    backdrop = backdrop,
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    MochiBarIconButton(onClick = {
                        player.play()
                        playing = true
                        controlsVisible = true
                    }) {
                        MochiLucideIcon("play", tint = Color.White)
                    }
                }
            }
        }
    }
}

private fun timeLabel(ms: Long): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
