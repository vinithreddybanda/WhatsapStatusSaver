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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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

@Composable
fun GalleryScreen(viewModel: MainViewModel = viewModel()) {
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

    Box(Modifier.fillMaxSize().background(Color.Black)) {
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
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember { mutableStateOf(checkStoragePermission(context)) }
    var showAccessSheet by remember { mutableStateOf(!hasPermission) }

    val lightbox = rememberMochiLightboxState()
    val backdrop = rememberMochiBackdrop()
    val permissionSheet = rememberMochiSheetState()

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
                    Image(
                        painter = rememberAsyncImagePainter(request),
                        contentDescription = if (status.isVideo) "Video status" else "Image status",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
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
                                            ) {
                                                change.consume()
                                            }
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
                        fontWeight = FontWeight.SemiBold,
                    )
                    MochiButton(onClick = { showAccessSheet = false; permissionSheet.hide(); requestAccess() }) {
                        androidx.compose.material3.Text("Continue", fontWeight = FontWeight.Bold)
                    }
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
            color = Color.White,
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
