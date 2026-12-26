package com.vinithreddybanda.statussaver

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.vinithreddybanda.statussaver.data.StatusMedia
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.effect.content.MochiBlurText
import ui.feice.mochi.basic.MochiLinearGauge
import ui.feice.mochi.basic.MochiTooltip
import ui.feice.mochi.basic.Text
import ui.feice.mochi.effect.glass.LocalMochiBackdrop
import ui.feice.mochi.effect.glass.MochiGlassCapsule
import ui.feice.mochi.effect.glass.mochiBackdropSource
import ui.feice.mochi.effect.glass.rememberMochiBackdrop
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.theme.MochiTheme

private enum class DragMode { Pending, Seek, Brightness, Volume }

@Composable
fun StatusVideoPlayer(media: StatusMedia) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val activity = remember(context) { context.findActivity() }
    val audio = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    val player = remember(media.uri) {
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(AudioAttributes.DEFAULT, true)
            setHandleAudioBecomingNoisy(true)
            setMediaItem(
                MediaItem.Builder()
                    .setUri(media.uri)
                    .setMediaId(media.uri.toString())
                    .build(),
            )
            playWhenReady = true
            prepare()
        }
    }

    var isPlaying by remember(media.uri) { mutableStateOf(false) }
    var duration by remember(media.uri) { mutableLongStateOf(0L) }
    var position by remember(media.uri) { mutableLongStateOf(0L) }
    var scrubPosition by remember(media.uri) { mutableLongStateOf(0L) }
    var isScrubbing by remember(media.uri) { mutableStateOf(false) }
    var controlsVisible by remember(media.uri) { mutableStateOf(true) }
    var playbackSpeed by remember(media.uri) { mutableFloatStateOf(1f) }
    var speedBeforeLongPress by remember(media.uri) { mutableFloatStateOf(1f) }
    var longPressSpeedActive by remember(media.uri) { mutableStateOf(false) }
    var controlsInteraction by remember(media.uri) { mutableIntStateOf(0) }
    var playbackError by remember(media.uri) { mutableStateOf<String?>(null) }
    var dragMode by remember { mutableStateOf(DragMode.Pending) }
    var dragStartPosition by remember { mutableLongStateOf(0L) }
    var dragStartX by remember { mutableFloatStateOf(0f) }
    var dragOriginX by remember { mutableFloatStateOf(0f) }
    var brightness by remember(activity) {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f,
        )
    }
    var volumeRemainder by remember { mutableFloatStateOf(0f) }
    var videoZoom by remember(media.uri) { mutableFloatStateOf(1f) }
    var videoOffset by remember(media.uri) { mutableStateOf(Offset.Zero) }
    var resizeMode by remember(media.uri) { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    val backdrop = rememberMochiBackdrop()

    fun revealControls() {
        controlsVisible = true
        controlsInteraction++
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                duration = player.duration.coerceAtLeast(0L)
                if (state == Player.STATE_ENDED) {
                    isPlaying = false
                    revealControls()
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (!isScrubbing) position = newPosition.positionMs.coerceAtLeast(0L)
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackError = error.errorCodeName
                player.playWhenReady = false
                revealControls()
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    DisposableEffect(owner, player, activity) {
        var resumeAfterBackground = false
        val originalBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    // A long-press speed modifier must never leak into background playback.
                    if (longPressSpeedActive) {
                        player.setPlaybackSpeed(speedBeforeLongPress)
                        playbackSpeed = speedBeforeLongPress
                        longPressSpeedActive = false
                    }
                    // Preserve playWhenReady while buffering as well as while actively rendering.
                    resumeAfterBackground = player.playWhenReady
                    player.pause()
                }
                Lifecycle.Event.ON_START -> {
                    if (resumeAfterBackground) {
                        player.play()
                        resumeAfterBackground = false
                    }
                }
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            if (longPressSpeedActive) {
                player.setPlaybackSpeed(speedBeforeLongPress)
                longPressSpeedActive = false
            }
            owner.lifecycle.removeObserver(observer)
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.window?.let { window ->
                window.attributes = window.attributes.apply {
                    screenBrightness = originalBrightness
                }
            }
        }
    }

    LaunchedEffect(player, isPlaying, isScrubbing) {
        while (true) {
            duration = player.duration.coerceAtLeast(0L)
            if (!isScrubbing) {
                position = player.currentPosition.coerceAtLeast(0L)
                scrubPosition = position
            }
            delay(if (isPlaying) 120L else 350L)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, controlsInteraction) {
        if (controlsVisible && isPlaying) {
            delay(3_200L)
            controlsVisible = false
        }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .mochiBackdropSource(backdrop)
            .pointerInput(player) {
                var holdSpeedStarted = false
                var speedBeforeHold = 1f
                detectTapGestures(
                    onPress = {
                        tryAwaitRelease()
                        if (holdSpeedStarted) {
                            player.setPlaybackSpeed(speedBeforeHold)
                            playbackSpeed = speedBeforeHold
                            longPressSpeedActive = false
                            holdSpeedStarted = false
                            revealControls()
                        }
                    },
                    onTap = {
                        if (controlsVisible) {
                            controlsVisible = false
                        } else {
                            revealControls()
                        }
                    },
                    onDoubleTap = { point ->
                        if (player.isCurrentMediaItemSeekable) {
                            val fraction = point.x / size.width.coerceAtLeast(1)
                            when {
                                fraction < 0.35f -> {
                                    player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                                }
                                fraction > 0.65f -> {
                                    player.seekTo(
                                        (player.currentPosition + 10_000L).coerceAtMost(
                                            player.duration.coerceAtLeast(0L),
                                        ),
                                    )
                                }
                                else -> {
                                    if (player.isPlaying) player.pause() else player.play()
                                }
                            }
                        } else {
                            if (player.isPlaying) player.pause() else player.play()
                        }
                        revealControls()
                    },
                    onLongPress = {
                        if (player.isPlaying) {
                            speedBeforeHold = player.playbackParameters.speed
                            speedBeforeLongPress = speedBeforeHold
                            holdSpeedStarted = true
                            longPressSpeedActive = true
                            player.setPlaybackSpeed(2f)
                            playbackSpeed = 2f
                            controlsVisible = false
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                )
            }
            .pointerInput(player, duration, isScrubbing) {
                detectDragGestures(
                    onDragStart = { point ->
                        dragMode = DragMode.Pending
                        dragStartPosition = player.currentPosition.coerceAtLeast(0L)
                        scrubPosition = dragStartPosition
                        dragStartX = point.x
                        dragOriginX = point.x
                        volumeRemainder = 0f
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        if (dragMode == DragMode.Pending) {
                            dragMode = when {
                                abs(amount.x) > abs(amount.y) * 1.15f -> DragMode.Seek
                                abs(amount.y) > abs(amount.x) * 1.15f && dragOriginX < size.width / 2f -> DragMode.Brightness
                                abs(amount.y) > abs(amount.x) * 1.15f -> DragMode.Volume
                                else -> DragMode.Pending
                            }
                            if (dragMode == DragMode.Seek) isScrubbing = true
                        }
                        when (dragMode) {
                            DragMode.Seek -> {
                                val delta = (change.position.x - dragStartX) / size.width.coerceAtLeast(1) * duration
                                scrubPosition = (dragStartPosition + delta.toLong()).coerceIn(0L, duration.coerceAtLeast(0L))
                            }
                            DragMode.Brightness -> {
                                brightness = (brightness - amount.y / size.height.coerceAtLeast(1) * 1.25f).coerceIn(0.02f, 1f)
                                activity?.window?.attributes = activity.window.attributes.apply {
                                    screenBrightness = brightness
                                }
                            }
                            DragMode.Volume -> {
                                val maxVolume = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                volumeRemainder += (-amount.y / size.height.coerceAtLeast(1)) * maxVolume * 1.8f
                                val step = volumeRemainder.toInt()
                                if (step != 0) {
                                    val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                                    audio.setStreamVolume(
                                        AudioManager.STREAM_MUSIC,
                                        (current + step).coerceIn(0, maxVolume),
                                        0,
                                    )
                                    volumeRemainder -= step
                                }
                            }
                            DragMode.Pending -> Unit
                        }
                        revealControls()
                    },
                    onDragEnd = {
                        if (dragMode == DragMode.Seek) {
                            player.seekTo(scrubPosition)
                            position = scrubPosition
                        }
                        isScrubbing = false
                        dragMode = DragMode.Pending
                    },
                    onDragCancel = {
                        isScrubbing = false
                        scrubPosition = player.currentPosition.coerceAtLeast(0L)
                        dragMode = DragMode.Pending
                    },
                )
            },
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize()
                .graphicsLayer {
                    scaleX = videoZoom
                    scaleY = videoZoom
                    translationX = videoOffset.x
                    translationY = videoOffset.y
                }
                .pointerInput(player) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        val nextZoom = (videoZoom * zoomChange).coerceIn(1f, 4f)
                        val maxX = size.width * (nextZoom - 1f) / 2f
                        val maxY = size.height * (nextZoom - 1f) / 2f
                        videoZoom = nextZoom
                        videoOffset = if (nextZoom <= 1.01f) {
                            Offset.Zero
                        } else {
                            Offset(
                                x = (videoOffset.x + pan.x * nextZoom).coerceIn(-maxX, maxX),
                                y = (videoOffset.y + pan.y * nextZoom).coerceIn(-maxY, maxY),
                            )
                        }
                    }
                },
            factory = {
                PlayerView(it).apply {
                    useController = false
                    resizeMode = resizeMode
                    setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)
                    setKeepContentOnPlayerReset(true)
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    this.player = player
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { view ->
                if (view.player !== player) view.player = player
                if (view.resizeMode != resizeMode) view.resizeMode = resizeMode
            },
        )

        if (controlsVisible) {
            CompositionLocalProvider(LocalMochiBackdrop provides backdrop) {
                MochiGlassCapsule(
                    backdrop = backdrop,
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 18.dp, end = 18.dp, bottom = 78.dp)
                        .fillMaxWidth(),
                    material = MochiTheme.materials.controlGlass,
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                timeLabel(if (isScrubbing) scrubPosition else position),
                                style = MochiTheme.textStyles.footnote,
                                color = Color.White,
                            )
                            Spacer(Modifier.weight(1f))
                            MochiTooltip("Playback speed") {
                                MochiBarIconButton(onClick = {
                                    playbackSpeed = when (playbackSpeed) {
                                        1f -> 1.25f
                                        1.25f -> 1.5f
                                        1.5f -> 2f
                                        else -> 1f
                                    }
                                    player.setPlaybackSpeed(playbackSpeed)
                                }) {
                                    MochiBlurText(
                                        text = "${playbackSpeed}×",
                                        color = Color.White,
                                        style = MochiTheme.textStyles.footnote,
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(timeLabel(duration), style = MochiTheme.textStyles.footnote, color = Color.White.copy(alpha = 0.72f))
                        }
                        MochiLinearGauge(
                            value = (if (isScrubbing) scrubPosition else position).toFloat(),
                            range = 0f..duration.toFloat().coerceAtLeast(1f),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.24f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(duration) {
                                    detectTapGestures { point ->
                                        if (duration > 0L) {
                                            val fraction = (point.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            val target = (fraction * duration).toLong()
                                            player.seekTo(target)
                                            position = target
                                            scrubPosition = target
                                            revealControls()
                                        }
                                    }
                                }
                                .pointerInput(duration) {
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            isScrubbing = true
                                            dragStartPosition = player.currentPosition.coerceAtLeast(0L)
                                            scrubPosition = dragStartPosition
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            if (duration > 0L) {
                                                val delta = (dragAmount / size.width.coerceAtLeast(1)) * duration
                                                scrubPosition = (scrubPosition + delta.toLong()).coerceIn(0L, duration)
                                                revealControls()
                                            }
                                        },
                                        onDragEnd = {
                                            player.seekTo(scrubPosition)
                                            position = scrubPosition
                                            isScrubbing = false
                                        },
                                        onDragCancel = {
                                            scrubPosition = player.currentPosition.coerceAtLeast(0L)
                                            isScrubbing = false
                                        },
                                    )
                                },
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            MochiTooltip("Back 10 seconds") {
                                MochiBarIconButton(onClick = {
                                    player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                                    revealControls()
                                }) {
                                    MochiLucideIcon("rewind", tint = Color.White, style = MochiIconStyle.Filled)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            MochiTooltip(if (isPlaying) "Pause" else "Play") {
                                MochiBarIconButton(onClick = {
                                    if (player.isPlaying) player.pause() else player.play()
                                    revealControls()
                                }) {
                                    MochiLucideIcon(
                                        if (isPlaying) "pause" else "play",
                                        tint = Color.White,
                                        style = MochiIconStyle.Filled,
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            MochiTooltip("Forward 10 seconds") {
                                MochiBarIconButton(onClick = {
                                    player.seekTo((player.currentPosition + 10_000L).coerceAtMost(duration))
                                    revealControls()
                                }) {
                                    MochiLucideIcon("fast-forward", tint = Color.White, style = MochiIconStyle.Filled)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            MochiTooltip(if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT) "Fill screen" else "Fit screen") {
                                MochiBarIconButton(onClick = {
                                    resizeMode = if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT) {
                                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    } else {
                                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    }
                                    revealControls()
                                }) {
                                    MochiLucideIcon(
                                        if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT) "maximize" else "minimize",
                                        tint = Color.White,
                                        style = MochiIconStyle.Filled,
                                    )
                                }
                            }
                        }
                        playbackError?.let { error ->
                            Text(
                                "Playback error: $error",
                                style = MochiTheme.textStyles.footnote,
                                color = Color.White,
                            )
                            MochiBarIconButton(onClick = {
                                playbackError = null
                                player.prepare()
                                player.play()
                            }) {
                                MochiLucideIcon("refresh-cw", tint = Color.White, style = MochiIconStyle.Filled)
                            }
                        }
                    }
                }
            }
        } else if (!isPlaying) {
            MochiBarIconButton(
                onClick = {
                    if (player.playbackState == Player.STATE_ENDED) player.seekTo(0L)
                    player.play()
                    revealControls()
                },
                modifier = Modifier.align(Alignment.Center),
            ) {
                MochiLucideIcon("play", tint = Color.White, style = MochiIconStyle.Filled)
            }
        }
    }
}

private fun timeLabel(ms: Long): String {
    val seconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = seconds / 3600L
    val minutes = (seconds % 3600L) / 60L
    val remainder = seconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, remainder)
    } else {
        "%d:%02d".format(minutes, remainder)
    }
}

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
