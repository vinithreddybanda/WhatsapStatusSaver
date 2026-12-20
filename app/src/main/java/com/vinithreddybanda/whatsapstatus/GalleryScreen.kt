package com.vinithreddybanda.whatsapstatus

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.basic.MochiTabBarDefaults
import ui.feice.mochi.basic.MochiToastState
import ui.feice.mochi.basic.MochiNotificationHost
import ui.feice.mochi.basic.rememberMochiNotificationState
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.navigation.MochiTabScaffold
import ui.feice.mochi.navigation.rememberMochiTabScaffoldState
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiLazyLargeTitleScaffold
import ui.feice.mochi.navigation.MochiNavHost
import ui.feice.mochi.navigation.MochiBackButton
import ui.feice.mochi.navigation.rememberMochiNavigator
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.effect.glass.mochiBackdropSource
import ui.feice.mochi.effect.glass.rememberMochiBackdrop
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.delay
import ui.feice.mochi.effect.content.MochiBlurText

@Composable
fun GalleryScreen(viewModel: MainViewModel = viewModel()) {
    val tabs = remember {
        persistentListOf(
            MochiTabItem("Statuses") { tint -> MochiLucideIcon("images", tint = tint) },
            MochiTabItem("Saved") { tint -> MochiLucideIcon("bookmark", tint = tint) },
            MochiTabItem("Studio") { tint -> MochiLucideIcon("pen-tool", tint = tint) },
        )
    }
    val tabState = rememberMochiTabScaffoldState()
    val nav = rememberMochiNavigator("home")
    val toast = rememberMochiToastState()
    val context = LocalContext.current
    val onboardingPrefs = remember(context) {
        context.getSharedPreferences("status_saver_onboarding", Context.MODE_PRIVATE)
    }
    var showOnboarding by rememberSaveable {
        mutableStateOf(!onboardingPrefs.getBoolean("completed", false))
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        MochiNavHost(nav, modifier = Modifier.fillMaxSize(), predictiveBack = true) { route ->
            if (route == "about") {
                MochiLazyLargeTitleScaffold(
                    title = "About",
                    subtitle = "Status Saver",
                    navigationIcon = { MochiBackButton() },
                    actions = {
                        MochiBarButton("Done", onClick = { nav.pop() }, navId = "status-saver.about")
                    },
                ) {
                    item {
                        MochiListSection(header = "Built with Mochi") {
                            MochiListRow(title = "iOS appearance", subtitle = "Pure-black canvas and frosted glass")
                            MochiListRow(title = "Adaptive materials", subtitle = "Frosted fallback on older Android")
                            MochiListRow(title = "Motion and navigation", subtitle = "Spring transitions and predictive back")
                        }
                    }
                }
            } else {
                MochiTabScaffold(
            items = tabs,
            adaptiveNavigation = false,
            state = tabState,
            behavior = MochiTabBarDefaults.iconOnlyBehavior(selectedLabelOnly = true),
            collapseOnScroll = true,
            onSelect = { index ->
                viewModel.onTabSelected(if (index == 1) StatusTab.Saved else StatusTab.All)
            },
            background = Color.Black,
        ) { index ->
            if (index == 2) {
                StatusStudioScreen(onSave = { toast.show("Draft saved") })
            } else {
                GalleryPage(viewModel = viewModel, pageIndex = index, isActive = tabState.selectedIndex == index, toast = toast, onOpenAbout = { nav.push("about") })
            }
            }
            }
        }
        MochiToastHost(state = toast)
        if (showOnboarding) {
            StatusSaverOnboarding(
                onContinue = {
                    onboardingPrefs.edit().putBoolean("completed", true).apply()
                    showOnboarding = false
                },
            )
        }
    }
}

@Composable
private fun StatusSaverOnboarding(onContinue: () -> Unit) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(180)
        reveal.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 210f))
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.size(76.dp),
                contentAlignment = Alignment.Center,
            ) {
                MochiLucideIcon(
                    "images",
                    size = 42.dp,
                    tint = Color(0xFF25D366),
                    contentDescription = null,
                )
            }
            MochiBlurText(
                if (reveal.value > 0.92f) "Status Saver" else "",
                style = androidx.compose.material3.MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White,
            )
            androidx.compose.material3.Text(
                "Your stories. Kept beautifully.",
                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                color = Color(0xFF9A9A9F),
            )
            Spacer(Modifier.height(22.dp))
            MochiButton(
                onClick = onContinue,
                style = MochiButtonStyle.ProminentGlass,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 54.dp,
            ) {
                androidx.compose.material3.Text("Continue")
                MochiLucideIcon("arrow-right", contentDescription = null)
            }
        }
    }
}

@Composable
private fun GalleryPage(viewModel: MainViewModel, pageIndex: Int, isActive: Boolean, toast: MochiToastState, onOpenAbout: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember { mutableStateOf(checkStoragePermission(context)) }
    var showAccessSheet by remember { mutableStateOf(!hasPermission) }
    var selectedStatus by remember { mutableStateOf<Status?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val filterTabs = remember { listOf(StatusTab.All, StatusTab.Images, StatusTab.Videos) }
    val lightbox = rememberMochiLightboxState()
    val backdrop = rememberMochiBackdrop()
    val permissionSheet = rememberMochiSheetState()
    val actionsSheet = rememberMochiSheetState()
    val indexingNotification = rememberMochiNotificationState()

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
                    Toast.makeText(context, "Open app settings to allow file access", Toast.LENGTH_LONG).show()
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

    LaunchedEffect(hasPermission, showAccessSheet, isActive) {
        if (!isActive) return@LaunchedEffect
        if (hasPermission) {
            showAccessSheet = false
            viewModel.getStatuses()
            permissionSheet.hide()
        } else if (showAccessSheet) {
            permissionSheet.show()
        }
    }
    LaunchedEffect(viewModel.isFetching, hasPermission, isActive) {
        if (!isActive || !hasPermission || !viewModel.isFetching) {
            indexingNotification.dismiss()
        } else {
            indexingNotification.show(
                title = "Indexing statuses",
                subtitle = "Scanning recent stories",
                message = "New media will appear as soon as indexing finishes.",
                time = "now",
                icon = { MochiLucideIcon("scan-search") },
            )
        }
    }
    LaunchedEffect(selectedStatus, isActive) {
        if (!isActive) return@LaunchedEffect
        if (selectedStatus != null) actionsSheet.show() else actionsSheet.hide()
    }

    val activeFilter = if (pageIndex == 1) StatusTab.Saved else viewModel.selectedTab
    val visible = viewModel.getVisibleStatusesForTab(activeFilter)
    val rows = remember(visible) { visible.chunked(2).map { it[0] to it.getOrNull(1) } }
    val allMedia = remember(viewModel.statusList, viewModel.savedStatusList) {
        (viewModel.statusList + viewModel.savedStatusList).distinctBy { it.path }.associateBy { it.path }
    }

    Box(Modifier.fillMaxSize()) {
        MochiLazyLargeTitleScaffold(
            title = if (pageIndex == 1) "Saved" else "Status Saver",
            subtitle = if (pageIndex == 1) "Stories you kept" else "Your recent stories",
            onRefresh = { if (hasPermission) viewModel.getStatuses(forceRefresh = true) },
            actions = {
                MochiBarIconButton(
                    onClick = onOpenAbout,
                    navId = "status-saver.about",
                    contentKey = "info",
                ) {
                    MochiLucideIcon("info", contentDescription = "About Status Saver")
                }
                MochiBarIconButton(
                    onClick = { if (hasPermission) viewModel.getStatuses(forceRefresh = true) },
                    enabled = hasPermission,
                    navId = "status-saver.refresh",
                    contentKey = "refresh",
                ) {
                    MochiLucideIcon("refresh-cw", contentDescription = "Refresh statuses")
                }
            },
            modifier = Modifier.fillMaxSize().mochiBackdropSource(backdrop),
        ) {
            item(key = "filters") {
                if (hasPermission && pageIndex == 0) {
                    MochiSegmentedControl(
                        selectedIndex = filterTabs.indexOf(viewModel.selectedTab).coerceAtLeast(0),
                        onSelect = { viewModel.onTabSelected(filterTabs[it]) },
                        items = persistentListOf("All", "Images", "Videos"),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else if (!hasPermission) {
                    AccessRequiredContent(onGrant = requestAccess)
                }
            }

            if (hasPermission) {
                when {
                    visible.isNotEmpty() -> {
                        items(rows, key = { it.first.path }, contentType = { "status-row" }) { pair ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                StatusCard(pair.first, lightbox, Modifier.weight(1f)) { selectedStatus = pair.first }
                                if (pair.second != null) {
                                    StatusCard(pair.second!!, lightbox, Modifier.weight(1f)) { selectedStatus = pair.second }
                                } else Spacer(Modifier.weight(1f))
                            }
                        }
                        if (viewModel.isFetching && viewModel.selectedTab != StatusTab.Saved) {
                            item(key = "loading-more") {
                                MochiListSection { MochiListRow(title = "Loading more statuses", loading = true) }
                            }
                        }
                    }
                    (viewModel.isFetching && activeFilter != StatusTab.Saved) ||
                        (viewModel.isSavedFetching && activeFilter == StatusTab.Saved) -> {
                        item(key = "loading") {
                            MochiListSection {
                                MochiListRow(title = "Finding recent statuses", subtitle = "Your gallery will appear here.", loading = true)
                            }
                        }
                    }
                    else -> item(key = "empty") {
                        EmptyGallery(
                            if (pageIndex == 1) "Nothing saved yet" else "No statuses found",
                            if (pageIndex == 1) "Save a story and it will appear here."
                            else "New WhatsApp stories will appear here automatically.",
                        )
                    }
                }
            }
        }

        MochiLightbox(
            state = lightbox,
            backdrop = backdrop,
            targetAspectRatio = 3f / 4f,
            caption = { key ->
                allMedia[key]?.let {
                    androidx.compose.material3.Text(it.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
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
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Image(
                        painter = rememberAsyncImagePainter(request),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (status.isVideo) {
                        MochiButton(
                            onClick = { openStatusFile(context, status.file) },
                            style = MochiButtonStyle.Glass,
                        ) {
                            MochiLucideIcon("play", contentDescription = "Play video")
                            androidx.compose.material3.Text("Play video")
                        }
                    }
                }
            }
        }

        MochiSheet(state = permissionSheet, onDismiss = { showAccessSheet = false }) {
            MochiSheetHeader(
                title = "Allow gallery access",
                navigationIcon = {
                    MochiBarIconButton(onClick = { showAccessSheet = false; permissionSheet.hide() }) {
                        MochiLucideIcon("x", contentDescription = "Close")
                    }
                },
            )
            MochiSheetContent {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    MochiLucideIcon("folder-open", size = 36.dp, contentDescription = null)
                    androidx.compose.material3.Text(
                        "Status Saver needs access to the WhatsApp status folder to display, save and share media already on your device.",
                    )
                    MochiButton(onClick = { showAccessSheet = false; permissionSheet.hide(); requestAccess() }) {
                        androidx.compose.material3.Text("Continue")
                    }
                }
            }
        }

        MochiNotificationHost(state = indexingNotification)

        MochiDialog(
            visible = showDeleteDialog,
            onDismissRequest = { showDeleteDialog = false },
            title = "Delete saved status?",
            message = "This removes the saved copy from Status Saver.",
            icon = { MochiLucideIcon("trash-2", contentDescription = null) },
            actions = persistentListOf(
                MochiDialogAction("Cancel", MochiDialogActionRole.Cancel),
                MochiDialogAction("Delete", MochiDialogActionRole.Destructive) {
                    selectedStatus?.let { status ->
                        viewModel.deleteStatus(status) { ok ->
                            toast.show(if (ok) "Removed from saved" else "Couldn't delete this status")
                            selectedStatus = null
                        }
                    }
                },
            ),
        )

        MochiSheet(state = actionsSheet, onDismiss = { selectedStatus = null }) {
            selectedStatus?.let { status ->
                MochiSheetHeader(
                    title = "Status actions",
                    navigationIcon = {
                        MochiBarIconButton(onClick = { selectedStatus = null; actionsSheet.hide() }) {
                            MochiLucideIcon("x", contentDescription = "Close")
                        }
                    },
                )
                MochiSheetContent {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        MochiListSection {
                            MochiListRow(
                                title = status.title,
                                subtitle = formatStatusTime(status.timestamp),
                                leading = { MochiLucideIcon(if (status.isVideo) "video" else "image") },
                            )
                        }
                        MochiListSection(header = "Actions") {
                            if (pageIndex == 1) {
                                MochiListRow(
                                    title = "Delete saved status",
                                    leading = { MochiLucideIcon("trash-2") },
                                    destructive = true,
                                    onClick = { showDeleteDialog = true },
                                )
                            } else {
                                MochiListRow(
                                    title = "Save to StatusSaver",
                                    leading = { MochiLucideIcon("download") },
                                    onClick = {
                                        viewModel.saveStatus(status) { ok ->
                                            if (ok) {
                                                toast.showUndo("Saved to StatusSaver", actionLabel = "Undo") {
                                                    viewModel.deleteStatus(status) { }
                                                }
                                            } else {
                                                toast.show("Couldn't save this status")
                                            }
                                            selectedStatus = null
                                        }
                                    },
                                )
                            }
                            MochiListRow(title = "Share", leading = { MochiLucideIcon("share-2") }, onClick = {
                                actionsSheet.hide(); selectedStatus = null; shareStatusFile(context, status.file, true)
                            })
                            MochiListRow(title = "Send to WhatsApp", leading = { MochiLucideIcon("message-circle") }, onClick = {
                                actionsSheet.hide(); selectedStatus = null; shareStatusFile(context, status.file, false)
                            })
                            MochiListRow(title = "Open with another app", leading = { MochiLucideIcon("external-link") }, onClick = {
                                actionsSheet.hide(); selectedStatus = null; openStatusFile(context, status.file)
                            })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusStudioScreen(onSave: () -> Unit) {
    var message by rememberSaveable { mutableStateOf("") }
    var brushWidth by remember { mutableFloatStateOf(5f) }
    val strokes = remember { mutableStateListOf<MutableList<androidx.compose.ui.geometry.Offset>>() }

    MochiLazyLargeTitleScaffold(
        title = "Studio",
        subtitle = "Write or sketch a status",
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "studio-intro") {
            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                androidx.compose.material3.Text(
                    "Make it yours",
                    style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                androidx.compose.material3.Text(
                    "A quiet canvas for a thought, a note, or a quick sketch.",
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "studio-writing") {
            MochiListSection(header = "Writing") {
                MochiTextField(
                    value = message,
                    onValueChange = { message = it },
                    placeholder = "Write something worth sharing…",
                    singleLine = false,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = "${message.length} characters",
                    maxLength = 180,
                )
            }
        }
        item(key = "studio-drawing") {
            Column(
                Modifier.fillMaxWidth().padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                androidx.compose.material3.Text(
                    "Drawing",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(224.dp)
                        .clip(MochiRoundedRectangle(24.dp))
                        .background(Color(0xFF111114))
                        .pointerInput(brushWidth) {
                            detectDragGestures(
                                onDragStart = { point -> strokes.add(mutableStateListOf(point)) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    strokes.lastOrNull()?.add(change.position)
                                },
                            )
                        },
                ) {
                    strokes.forEach { stroke ->
                        for (index in 1 until stroke.size) {
                            drawLine(
                                color = Color.White,
                                start = stroke[index - 1],
                                end = stroke[index],
                                strokeWidth = brushWidth,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MochiLucideIcon("pencil", contentDescription = "Brush size")
                    MochiSlider(
                        value = brushWidth,
                        onValueChange = { brushWidth = it },
                        valueRange = 2f..18f,
                        modifier = Modifier.weight(1f),
                    )
                    androidx.compose.material3.Text(
                        brushWidth.toInt().toString(),
                        style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                    )
                }
                MochiButtonGroup {
                    MochiIconButton(
                        onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                        style = MochiButtonStyle.Glass,
                    ) { MochiLucideIcon("undo-2", contentDescription = "Undo stroke") }
                    MochiIconButton(
                        onClick = { strokes.clear() },
                        style = MochiButtonStyle.Glass,
                    ) { MochiLucideIcon("trash-2", contentDescription = "Clear canvas") }
                }
            }
        }
        item(key = "studio-actions") {
            Row(
                Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                MochiButton(
                    onClick = onSave,
                    enabled = message.isNotBlank() || strokes.isNotEmpty(),
                    style = MochiButtonStyle.ProminentGlass,
                ) {
                    MochiLucideIcon("check", contentDescription = null)
                    Text("Save draft")
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    status: Status,
    lightbox: MochiLightboxState,
    modifier: Modifier = Modifier,
    onOptions: () -> Unit,
) {
    val context = LocalContext.current
    val cacheKey = remember(status.path, status.timestamp) { "${status.path}:${status.timestamp}" }
    val request = remember(cacheKey, status.isVideo) {
        ImageRequest.Builder(context)
            .data(status.file)
            .size(512)
            .memoryCacheKey(cacheKey)
            .diskCacheKey(cacheKey)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(false)
            .apply { if (status.isVideo) decoderFactory(VideoFrameDecoder.Factory()) }
            .build()
    }
    val painter = rememberAsyncImagePainter(request)
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.78f)
                .mochiLightboxSource(lightbox, key = status.path, cornerRadius = 18.dp)
                .clip(MochiRoundedRectangle(18.dp))
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { lightbox.open(status.path) },
                    onLongClick = { lightbox.open(status.path) },
                ),
        ) {
            Image(
                painter = painter,
                contentDescription = if (status.isVideo) "Video status" else "Image status",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (status.isVideo) {
                Box(Modifier.align(Alignment.Center).size(42.dp), contentAlignment = Alignment.Center) {
                    MochiLucideIcon("play", size = 25.dp, contentDescription = "Play video", tint = Color.White)
                }
            }
            MochiIconButton(
                onClick = onOptions,
                style = MochiButtonStyle.Glass,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
            ) {
                MochiLucideIcon("more-horizontal", contentDescription = "Status options")
            }
        }
        androidx.compose.material3.Text(
            formatStatusTime(status.timestamp),
            modifier = Modifier.padding(start = 3.dp, top = 7.dp, bottom = 3.dp),
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EmptyGallery(title: String, subtitle: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 56.dp, horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MochiLucideIcon("folder-open", size = 34.dp, contentDescription = null)
        androidx.compose.material3.Text(title, style = androidx.compose.material3.MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        androidx.compose.material3.Text(subtitle, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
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

private fun checkStoragePermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
    else ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

private fun openStatusFile(context: Context, file: File) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mediaMimeType(file))
            clipData = ClipData.newUri(context.contentResolver, file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No compatible app found to open this media", Toast.LENGTH_SHORT).show()
    }
}

private fun shareStatusFile(context: Context, file: File, share: Boolean) {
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
        Toast.makeText(context, if (share) "No app available to share this media" else "WhatsApp is not installed", Toast.LENGTH_SHORT).show()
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
