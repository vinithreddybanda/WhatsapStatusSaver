package com.vinithreddybanda.whatsapstatus

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import ui.feice.mochi.basic.MochiActivityIndicator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import coil.decode.VideoFrameDecoder
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.vinithreddybanda.whatsapstatus.model.Status
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.*
import ui.feice.mochi.basic.MochiIconDropdown
import ui.feice.mochi.basic.MochiItem
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.basic.MochiTabBarDefaults
import ui.feice.mochi.basic.MochiToastState
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.navigation.MochiTabScaffold
import ui.feice.mochi.navigation.rememberMochiTabScaffoldState
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiLazyLargeTitleScaffold
import ui.feice.mochi.navigation.MochiNavHost
import ui.feice.mochi.navigation.rememberMochiNavigator
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.effect.glass.mochiBackdropSource
import ui.feice.mochi.effect.glass.rememberMochiBackdrop
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.graphicsLayer
import ui.feice.mochi.effect.content.mochiBlurAlpha
import ui.feice.mochi.effect.content.mochiBlur
import androidx.compose.ui.res.painterResource

@Composable
fun GalleryScreen(
    viewModel: MainViewModel = viewModel(),
    themeMode: String = "System",
    onThemeModeChange: (String) -> Unit = {},
) {
    val darkSurface = when (themeMode) {
        "Light" -> false
        "Dark" -> true
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }
    val tabs = remember {
        persistentListOf(
            MochiTabItem("All") { tint -> MochiLucideIcon("images", tint = tint) },
            MochiTabItem("Images") { tint -> MochiLucideIcon("image", tint = tint) },
            MochiTabItem("Videos") { tint -> MochiLucideIcon("video", tint = tint) },
            MochiTabItem("Saved") { tint -> MochiLucideIcon("bookmark", tint = tint) },
        )
    }
    val tabState = rememberMochiTabScaffoldState()
    val nav = rememberMochiNavigator("home")
    val toast = rememberMochiToastState()

    Box(Modifier.fillMaxSize().background(if (darkSurface) Color.Black else Color(0xFFF5F5F7))) {
        MochiNavHost(nav, modifier = Modifier.fillMaxSize(), predictiveBack = true) { _ ->
            androidx.activity.compose.BackHandler(enabled = tabState.selectedIndex != 0) {
                tabState.select(0)
                viewModel.onTabSelected(StatusTab.All)
            }
            MochiTabScaffold(
                items = tabs,
                adaptiveNavigation = false,
                state = tabState,
                behavior = MochiTabBarDefaults.iconOnlyBehavior(selectedLabelOnly = true),
                collapseOnScroll = true,
                onSelect = { index ->
                    viewModel.onTabSelected(
                        when (index) {
                            1 -> StatusTab.Images
                            2 -> StatusTab.Videos
                            3 -> StatusTab.Saved
                            else -> StatusTab.All
                        },
                    )
                },
                background = Color.Black,
            ) { index ->
                GalleryPage(
                    viewModel = viewModel,
                    pageIndex = index,
                    isActive = tabState.selectedIndex == index,
                    toast = toast,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                )
            }
            MochiToastHost(state = toast)
        }
    }
}

@Composable
private fun GalleryPage(
    viewModel: MainViewModel,
    pageIndex: Int,
    isActive: Boolean,
    toast: MochiToastState,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember { mutableStateOf(checkStoragePermission(context)) }

    val lightbox = rememberMochiLightboxState()
    val backdrop = rememberMochiBackdrop()
    val settingsSheet = rememberMochiSheetState(
        detents = listOf(MochiSheetDetent.Large),
        initial = MochiSheetDetent.Large,
    )
    val aboutSheet = rememberMochiSheetState(
        detents = listOf(MochiSheetDetent.Large),
        initial = MochiSheetDetent.Large,
    )
    var showOnboarding by remember {
        mutableStateOf(!context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
            .getBoolean("onboarding_complete", false))
    }
    var onboardingVisible by remember { mutableStateOf(false) }
    var onboardingStep by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(showOnboarding) {
        if (showOnboarding) {
            delay(280)
            onboardingVisible = true
        }
    }
    LaunchedEffect(isActive) {
        if (isActive) {
            val complete = context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
                .getBoolean("onboarding_complete", false)
            showOnboarding = !complete
            onboardingVisible = !complete
        }
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { hasPermission = checkStoragePermission(context) }
    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    val requestAccess = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = "package:${context.packageName}".toUri()
            }
            try {
                settingsLauncher.launch(intent)
            } catch (_: Exception) {
                try {
                    settingsLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                } catch (_: Exception) {
                    toast.show("Open app settings to allow file access")
                }
            }
        } else {
            legacyPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    DisposableEffect(lifecycleOwner, isActive) {
        if (!isActive) return@DisposableEffect onDispose { }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = checkStoragePermission(context)
                if (hasPermission) viewModel.getStatuses()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasPermission, isActive) {
        if (isActive && hasPermission) viewModel.getStatuses()
    }
    LaunchedEffect(hasPermission, onboardingStep, showOnboarding) {
        if (hasPermission && showOnboarding && onboardingStep == 1) {
            context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
                .edit().putBoolean("onboarding_complete", true).apply()
            showOnboarding = false
            onboardingVisible = false
        }
    }

    val activeFilter = when (pageIndex) {
        1 -> StatusTab.Images
        2 -> StatusTab.Videos
        3 -> StatusTab.Saved
        else -> StatusTab.All
    }
    val visible = viewModel.getStatusesForTab(activeFilter)
    val mediaKeys = remember(visible) { visible.map { it.path } }
    val allMedia = remember(viewModel.statusList, viewModel.savedStatusList) {
        (viewModel.statusList + viewModel.savedStatusList).distinctBy { it.path }.associateBy { it.path }
    }

    Box(Modifier.fillMaxSize()) {
        MochiLazyLargeTitleScaffold(
            title = "Status Saver",
            contentSpacing = 12.dp,
            onRefresh = {
                if (hasPermission) viewModel.getStatuses(forceRefresh = true)
            },
            modifier = Modifier.fillMaxSize().mochiBackdropSource(backdrop),
        ) {
            if (!hasPermission) {
                item(key = "permission-required") {
                    AccessRequiredContent(onGrant = requestAccess)
                }
            } else if (visible.isNotEmpty()) {
                item(key = "bento-gallery") {
                    val columns = remember(visible) {
                        val left = mutableListOf<Status>()
                        val right = mutableListOf<Status>()
                        var leftHeight = 0f
                        var rightHeight = 0f
                        visible.forEach { item ->
                            val ratio = (item.aspectRatio ?: 0.82f).coerceIn(0.62f, 1.42f)
                            val estimatedHeight = 1f / ratio
                            if (leftHeight <= rightHeight) {
                                left += item
                                leftHeight += estimatedHeight
                            } else {
                                right += item
                                rightHeight += estimatedHeight
                            }
                        }
                        left to right
                    }
                    val leftColumn = columns.first
                    val rightColumn = columns.second
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            leftColumn.forEach { status ->
                                StatusCard(
                                    status = status,
                                    lightbox = lightbox,
                                    modifier = Modifier.fillMaxWidth(),
                                    isSaved = pageIndex == 3,
                                    onMoreAction = { action ->
                                        when (action) {
                                            0 -> if (pageIndex == 3) {
                                                viewModel.deleteSavedStatusWithUndo(status) { ok ->
                                                    toast.show(if (ok) "Deleted" else "Could not delete this status")
                                                }
                                            } else viewModel.saveStatus(status) { ok ->
                                                toast.show(if (ok) "Saved" else "Could not save this status")
                                            }
                                            1 -> shareStatusFile(context, status.file, true) { toast.show(it) }
                                            2 -> openStatusFile(context, status.file) { toast.show(it) }
                                        }
                                    },
                                    onClick = { lightbox.open(status.path) },
                                )
                            }
                        }
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rightColumn.forEach { status ->
                                StatusCard(
                                    status = status,
                                    lightbox = lightbox,
                                    modifier = Modifier.fillMaxWidth(),
                                    isSaved = pageIndex == 3,
                                    onMoreAction = { action ->
                                        when (action) {
                                            0 -> if (pageIndex == 3) {
                                                viewModel.deleteSavedStatusWithUndo(status) { ok ->
                                                    toast.show(if (ok) "Deleted" else "Could not delete this status")
                                                }
                                            } else viewModel.saveStatus(status) { ok ->
                                                toast.show(if (ok) "Saved" else "Could not save this status")
                                            }
                                            1 -> shareStatusFile(context, status.file, true) { toast.show(it) }
                                            2 -> openStatusFile(context, status.file) { toast.show(it) }
                                        }
                                    },
                                    onClick = { lightbox.open(status.path) },
                                )
                            }
                        }
                    }
                }
            } else if (viewModel.isFetching ||
                (activeFilter == StatusTab.Saved && viewModel.isSavedFetching)
            ) {
                item(key = "loading") {
                    Box(
                        Modifier.fillMaxWidth().padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        MochiActivityIndicator(size = 28.dp)
                    }
                }
            } else {
                item(key = "empty") {
                    EmptyGallery(if (pageIndex == 3) "Nothing saved yet" else "No statuses found")
                }
            }
        }

        MochiLightbox(
            state = lightbox,
            backdrop = backdrop,
            targetAspectRatio = (allMedia[lightbox.activeKey as? String ?: ""]?.aspectRatio ?: (9f / 16f)).coerceIn(0.35f, 2.4f),
        ) { key ->
            allMedia[key]?.let { status ->
                val request = remember(status.path, status.timestamp) {
                    ImageRequest.Builder(context)
                        .data(status.file)
                        .size(1600)
                        .memoryCacheKey("${status.path}:${status.timestamp}")
                        .crossfade(false)
                        .apply { if (status.isVideo) decoderFactory(VideoFrameDecoder.Factory()) }
                        .build()
                }
                Box(Modifier.fillMaxSize()) {
                    if (status.isVideo) {
                        VideoStatusPlayer(
                            file = status.file,
                            onSwipe = { next ->
                                val currentIndex = mediaKeys.indexOf(key.toString())
                                val nextIndex = if (next) currentIndex + 1 else currentIndex - 1
                                mediaKeys.getOrNull(nextIndex)?.let(lightbox::open)
                            },
                        )
                    } else {
                        var magnified by remember(key) { mutableStateOf(false) }
                        Image(
                            painter = rememberAsyncImagePainter(request),
                            contentDescription = "Image status. Hold to magnify.",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .scale(if (magnified) 2f else 1f)
                                .pointerInput(key) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val longPress = awaitLongPressOrCancellation(down.id)
                                        if (longPress != null) {
                                            magnified = true
                                            waitForUpOrCancellation()
                                            magnified = false
                                        }
                                    }
                                }
                                .pointerInput(key, mediaKeys) {
                                    var totalX = 0f
                                    var totalY = 0f
                                    awaitEachGesture {
                                        val down = awaitFirstDown(
                                            requireUnconsumed = false,
                                            pass = PointerEventPass.Initial,
                                        )
                                        totalX = 0f
                                        totalY = 0f
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (change.pressed) {
                                                val delta = change.positionChange()
                                                totalX += delta.x
                                                totalY += delta.y
                                                if (kotlin.math.abs(totalX) > viewConfiguration.touchSlop &&
                                                    kotlin.math.abs(totalX) > kotlin.math.abs(totalY)
                                                ) change.consume()
                                            } else {
                                                val threshold = 64.dp.toPx()
                                                if (kotlin.math.abs(totalX) > threshold &&
                                                    kotlin.math.abs(totalX) > kotlin.math.abs(totalY)
                                                ) {
                                                    val currentIndex = mediaKeys.indexOf(key.toString())
                                                    val nextIndex = if (totalX < 0f) currentIndex + 1 else currentIndex - 1
                                                    mediaKeys.getOrNull(nextIndex)?.let(lightbox::open)
                                                }
                                                break
                                            }
                                        }
                                    }
                                },
                        )
                    }
                    Row(
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(Modifier.size(44.dp))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            androidx.compose.material3.Text(
                                status.file.nameWithoutExtension,
                                color = Color.White,
                                style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        MochiBarIconButton(onClick = { lightbox.dismiss() }) {
                            MochiLucideIcon("x", size = 20.dp, contentDescription = "Close viewer")
                        }
                    }
                    Row(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 22.dp)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (pageIndex == 3) {
                            MochiIconButton(
                                onClick = {
                                    viewModel.deleteSavedStatusWithUndo(status) { ok ->
                                        if (ok) {
                                            toast.showUndo(
                                                title = "Deleted",
                                                actionLabel = "Undo",
                                                durationMillis = 5000,
                                            ) {
                                                viewModel.undoDeleteSavedStatus(status) { restored ->
                                                    if (!restored) toast.show("Couldn't restore this status")
                                                }
                                            }
                                        } else {
                                            toast.show("Couldn't delete this status")
                                        }
                                        lightbox.dismiss()
                                    }
                                },
                                style = MochiButtonStyle.Glass,
                            ) {
                                MochiLucideIcon("trash-2", size = 22.dp, contentDescription = "Delete")
                            }
                        } else {
                            MochiIconButton(
                                onClick = {
                                    viewModel.saveStatus(status) { ok ->
                                        if (!ok) toast.show("Couldn't save this status")
                                        lightbox.dismiss()
                                    }
                                },
                                style = MochiButtonStyle.Glass,
                            ) {
                                MochiLucideIcon("download", size = 22.dp, contentDescription = "Save")
                            }
                        }
                        MochiIconButton(
                            onClick = {
                                lightbox.dismiss()
                                shareStatusFile(context, status.file, true) { toast.show(it) }
                            },
                            style = MochiButtonStyle.Glass,
                        ) {
                            MochiLucideIcon("share-2", size = 22.dp, contentDescription = "Share")
                        }
                        MochiIconButton(
                            onClick = {
                                lightbox.dismiss()
                                shareStatusFile(context, status.file, false) { toast.show(it) }
                            },
                            style = MochiButtonStyle.Glass,
                        ) {
                            MochiLucideIcon("message-circle", size = 22.dp, contentDescription = "Send to WhatsApp")
                        }
                        MochiIconButton(
                            onClick = {
                                lightbox.dismiss()
                                openStatusFile(context, status.file) { toast.show(it) }
                            },
                            style = MochiButtonStyle.Glass,
                        ) {
                            MochiLucideIcon("external-link", size = 22.dp, contentDescription = "Open with")
                        }
                    }
                }
            }
        }


        MochiBarIconButton(
            onClick = { settingsSheet.show() },
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 2.dp, end = 12.dp),
        ) {
            MochiLucideIcon("settings-2", size = 21.dp, contentDescription = "Settings")
        }

        MochiSheet(state = settingsSheet, onDismiss = { settingsSheet.hide() }) {
            MochiSheetHeader(
                title = "Settings",
                navigationIcon = {
                    MochiBarIconButton(onClick = { settingsSheet.hide() }) {
                        MochiLucideIcon("x", contentDescription = "Close")
                    }
                },
            )
            MochiSheetContent {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MochiListSection(header = "Appearance") {
                        listOf("System", "Light", "Dark").forEach { mode ->
                            MochiListRow(
                                title = mode,
                                subtitle = if (themeMode == mode) "Selected" else null,
                                leading = {
                                    MochiLucideIcon(
                                        when (mode) {
                                            "Light" -> "sun"
                                            "Dark" -> "moon"
                                            else -> "smartphone"
                                        },
                                    )
                                },
                                onClick = { onThemeModeChange(mode) },
                            )
                        }
                    }
                    MochiListSection(header = "App") {
                        MochiListRow(
                            title = "Replay welcome",
                            subtitle = "Show the introduction again",
                            leading = { MochiLucideIcon("sparkles") },
                            onClick = {
                                settingsSheet.hide()
                                onboardingStep = 0
                                showOnboarding = true
                                onboardingVisible = true
                            },
                        )
                        MochiListRow(
                            title = "About",
                            subtitle = "Version, privacy and open-source information",
                            leading = { MochiLucideIcon("info") },
                            onClick = {
                                settingsSheet.hide()
                                aboutSheet.show()
                            },
                        )
                    }
                }
            }
        }

        MochiSheet(state = aboutSheet, onDismiss = { aboutSheet.hide() }) {
            MochiSheetHeader(
                title = "About Status Saver",
                navigationIcon = {
                    MochiBarIconButton(onClick = { aboutSheet.hide() }) {
                        MochiLucideIcon("arrow-left", contentDescription = "Back")
                    }
                },
            )
            MochiSheetContent {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MochiLucideIcon("images", size = 38.dp, contentDescription = null)
                    androidx.compose.material3.Text(
                        "Status Saver",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    androidx.compose.material3.Text(
                        "Save and share WhatsApp status media already available on your device. " +
                            "Your media stays on your device; this app does not upload it to a server.",
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    androidx.compose.material3.Text(
                        "Built with Jetpack Compose, Media3 and Mochi Compose.",
                        color = Color(0xFFB8B8C0),
                    )
                    androidx.compose.material3.Text(
                        "Open source · Version 1.1",
                        color = Color(0xFF8E8E98),
                        style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        if (isActive && showOnboarding && onboardingVisible) {
            var iconStarted by remember { mutableStateOf(false) }
            LaunchedEffect(onboardingStep) {
                if (onboardingStep == 0) {
                    iconStarted = false
                    delay(180)
                    iconStarted = true
                }
            }
            val iconScale by animateFloatAsState(
                targetValue = if (iconStarted) 1f else 0.7f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 170f),
                label = "mochi-app-icon-scale",
            )
            val inkProgress by animateFloatAsState(
                targetValue = if (onboardingStep == 0) 1f else 0f,
                animationSpec = tween(1050, easing = FastOutSlowInEasing),
                label = "mochi-app-name-reveal",
            )
            Column(
                Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(1f))
                if (onboardingStep == 0) {
                    Image(
                        painter = painterResource(R.mipmap.ic_launcher),
                        contentDescription = "Status Saver",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(168.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                                alpha = if (iconStarted) 1f else 0f
                                mochiBlurAlpha(if (iconStarted) 1f else 0f, if (iconStarted) 0.dp else 14.dp, continuous = true)
                            }
                            .mochiBlur(continuous = true) { if (iconStarted) 0.dp else 14.dp },
                    )
                    Spacer(Modifier.height(20.dp))
                    Box(
                        Modifier.fillMaxWidth().height(96.dp).padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Text(
                            text = "Status Saver",
                            style = androidx.compose.material3.MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.graphicsLayer {
                                alpha = inkProgress
                                scaleX = 0.96f + 0.04f * inkProgress
                                scaleY = 0.96f + 0.04f * inkProgress
                                mochiBlurAlpha(inkProgress, 10.dp * (1f - inkProgress), continuous = true)
                            }.mochiBlur(continuous = true) { 10.dp * (1f - inkProgress) },
                        )
                    }
                } else {
                    MochiLucideIcon("folder-open", size = 52.dp, contentDescription = null)
                    Spacer(Modifier.height(24.dp))
                    androidx.compose.material3.Text(
                        "Allow access",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    androidx.compose.material3.Text(
                        "Status Saver needs access to display and save WhatsApp status media stored on your device.",
                        color = Color(0xFFB8B8C0),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(2) { index ->
                        Box(
                            Modifier.size(6.dp).clip(MochiRoundedRectangle(6.dp))
                                .background(if (index == onboardingStep) Color.White else Color.White.copy(alpha = 0.28f)),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                MochiButton(
                    onClick = {
                        if (onboardingStep == 0) onboardingStep = 1 else requestAccess()
                    },
                    style = MochiButtonStyle.Glass,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    minHeight = 54.dp,
                ) {
                    androidx.compose.material3.Text(
                        if (onboardingStep == 0) "Continue" else "Allow access",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StatusCard(
    status: Status,
    lightbox: MochiLightboxState,
    modifier: Modifier = Modifier,
    isSaved: Boolean,
    onMoreAction: (Int) -> Unit,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val cacheKey = remember(status.path, status.timestamp) { "${status.path}:${status.timestamp}" }
    val request = remember(cacheKey, status.isVideo) {
        ImageRequest.Builder(context)
            .data(status.file)
            .size(640)
            .memoryCacheKey(cacheKey)
            .diskCacheKey(cacheKey)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(false)
            .apply { if (status.isVideo) decoderFactory(VideoFrameDecoder.Factory()) }
            .build()
    }
    val painter = rememberAsyncImagePainter(request)
    val thumbnailRatio = (status.aspectRatio ?: if (status.isVideo) 0.78f else 0.82f)
        .coerceIn(0.62f, 1.42f)

    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(thumbnailRatio)
                .clip(MochiRoundedRectangle(18.dp))
                .mochiLightboxSource(lightbox, key = status.path, cornerRadius = 18.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                ),
        ) {
            Image(
                painter = painter,
                contentDescription = if (status.isVideo) "Video status" else "Image status",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(start = 3.dp, top = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            androidx.compose.material3.Text(
                formatStatusTime(status.timestamp),
                modifier = Modifier.weight(1f),
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFFB8B8C0),
                textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val menuItems = remember(isSaved) {
                if (isSaved) persistentListOf(
                    MochiItem(label = "Delete", destructive = true, icon = { tint -> MochiLucideIcon("trash-2", tint = tint) }),
                    MochiItem(label = "Share", icon = { tint -> MochiLucideIcon("share-2", tint = tint) }),
                    MochiItem(label = "Open with", icon = { tint -> MochiLucideIcon("external-link", tint = tint) }),
                ) else persistentListOf(
                    MochiItem(label = "Save", icon = { tint -> MochiLucideIcon("download", tint = tint) }),
                    MochiItem(label = "Share", icon = { tint -> MochiLucideIcon("share-2", tint = tint) }),
                    MochiItem(label = "Open with", icon = { tint -> MochiLucideIcon("external-link", tint = tint) }),
                )
            }
            var menuExpanded by remember(status.path) { mutableStateOf(false) }
            MochiIconDropdown(
                expanded = menuExpanded,
                onExpandedChange = { menuExpanded = it },
                items = menuItems,
                onItemClick = onMoreAction,
                size = 36.dp,
            ) {
                MochiLucideIcon("ellipsis", size = 19.dp, contentDescription = "More options")
            }
        }
    }
}

@Composable
private fun EmptyGallery(title: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 56.dp, horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MochiLucideIcon("folder-open", size = 34.dp, contentDescription = null, tint = Color(0xFF25D366))
        androidx.compose.material3.Text(
            title,
            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun AccessRequiredContent(onGrant: () -> Unit) {
    MochiListSection(header = "Permission required") {
        MochiListRow(
            title = "Access your WhatsApp statuses",
            subtitle = "Allow file access to load the media stored on your device.",
            leading = { MochiLucideIcon("folder-open") },
        )
        MochiListRow(title = "Continue", leading = { MochiLucideIcon("arrow-right") }, onClick = onGrant)
    }
}


@Composable
private fun VideoStatusPlayer(file: File, onSwipe: (next: Boolean) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val player = remember(file.absolutePath) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(file.toUri()))
            repeatMode = Player.REPEAT_MODE_OFF
            setAudioAttributes(androidx.media3.common.AudioAttributes.DEFAULT, true)
            setHandleAudioBecomingNoisy(true)
            prepare()
            playWhenReady = false
        }
    }
    var isPlaying by remember(player) { mutableStateOf(false) }
    var duration by remember(player) { mutableStateOf(0L) }
    var position by remember(player) { mutableStateOf(0L) }
    var seeking by remember(player) { mutableStateOf(false) }

    DisposableEffect(player, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) duration = player.duration.coerceAtLeast(0L)
            }
        }
        player.addListener(listener)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) player.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.removeListener(listener)
            player.release()
        }
    }
    LaunchedEffect(player, seeking) {
        while (true) {
            if (!seeking) {
                position = player.currentPosition.coerceAtLeast(0L)
                if (player.duration > 0L) duration = player.duration
            }
            delay(250)
        }
    }

    Box(
        Modifier.fillMaxSize().pointerInput(file, onSwipe) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                // Keep the playback seek/control region out of the gallery paging gesture.
                if (down.position.y > size.height - 120.dp.toPx()) return@awaitEachGesture
                var totalX = 0f
                var totalY = 0f
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.pressed) {
                        val delta = change.positionChange()
                        totalX += delta.x
                        totalY += delta.y
                    } else {
                        if (kotlin.math.abs(totalX) > 64.dp.toPx() &&
                            kotlin.math.abs(totalX) > kotlin.math.abs(totalY)
                        ) onSwipe(totalX < 0f)
                        break
                    }
                }
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = false
                    this.player = player
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    setBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            update = { it.player = player },
            modifier = Modifier.fillMaxSize(),
        )
        MochiIconButton(
            onClick = { if (player.isPlaying) player.pause() else player.play() },
            style = MochiButtonStyle.Glass,
        ) {
            MochiLucideIcon(
                if (isPlaying) "pause" else "play",
                size = 30.dp,
                contentDescription = if (isPlaying) "Pause video" else "Play video",
            )
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Slider(
                value = if (duration > 0L) position.coerceIn(0L, duration).toFloat() else 0f,
                onValueChange = {
                    seeking = true
                    position = it.toLong()
                },
                onValueChangeFinished = {
                    player.seekTo(position)
                    seeking = false
                },
                valueRange = 0f..(duration.coerceAtLeast(1L).toFloat()),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                ),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                androidx.compose.material3.Text(
                    formatPlaybackTime(position),
                    color = Color.White,
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                )
                androidx.compose.material3.Text(
                    formatPlaybackTime(duration),
                    color = Color.White,
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

private fun formatPlaybackTime(milliseconds: Long): String {
    val seconds = (milliseconds / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(Locale.ROOT, seconds / 60L, seconds % 60L)
}

private fun checkStoragePermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
    else ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

private fun openStatusFile(context: Context, file: File, onError: (String) -> Unit) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mediaMimeType(file))
            clipData = ClipData.newUri(context.contentResolver, file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        onError("No compatible app found to open this media")
    }
}

private fun shareStatusFile(context: Context, file: File, share: Boolean, onError: (String) -> Unit) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mediaMimeType(file)
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (!share) setPackage("com.whatsapp")
        }
        context.startActivity(if (share) Intent.createChooser(intent, "Share status") else intent)
    } catch (_: Exception) {
        onError(if (share) "No app available to share this media" else "WhatsApp is not installed")
    }
}

private fun mediaMimeType(file: File): String = when (file.extension.lowercase(Locale.ROOT)) {
    "mp4", "m4v", "3gp", "webm" -> "video/*"
    "gif" -> "image/gif"
    "png" -> "image/png"
    "webp" -> "image/webp"
    else -> "image/jpeg"
}

private fun formatStatusTime(timestamp: Long): String =
    SimpleDateFormat("dd MMM · hh:mm a", Locale.getDefault()).format(Date(timestamp))
