package com.vinithreddybanda.statussaver

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.vinithreddybanda.statussaver.data.MediaActions
import com.vinithreddybanda.statussaver.data.StatusMedia
import com.vinithreddybanda.statussaver.data.StatusRepository
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiSheet
import ui.feice.mochi.basic.mochiSheetBackdrop
import ui.feice.mochi.basic.rememberSaveableMochiSheetState
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.basic.MochiSlider
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.basic.MochiTabBar
import ui.feice.mochi.basic.MochiTabBarDefaults
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.basic.Text
import ui.feice.mochi.effect.glass.LocalMochiBackdrop
import ui.feice.mochi.effect.glass.MochiGlassCapsule
import ui.feice.mochi.effect.glass.mochiBackdropSource
import ui.feice.mochi.effect.glass.rememberMochiBackdrop
import ui.feice.mochi.ios.MochiIosTheme
import ui.feice.mochi.navigation.MochiNavHost
import ui.feice.mochi.navigation.rememberMochiNavigator
import java.text.DateFormat
import java.util.Date

private const val PREFS = "status_saver"
private const val FOLDERS = "status_folders"

@Composable
fun StatusSaverApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var folders by remember {
        mutableStateOf(prefs.getStringSet(FOLDERS, emptySet())?.toSet() ?: emptySet())
    }
    var darkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode", true)) }
    var saveFolderUri by remember { mutableStateOf(prefs.getString("save_folder", null)) }
    var onboardingPage by remember { mutableIntStateOf(if (folders.isEmpty()) 0 else 2) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var columns by remember { mutableIntStateOf(3) }
    var media by remember { mutableStateOf<List<StatusMedia>>(emptyList()) }
    var selectedMedia by remember { mutableStateOf<StatusMedia?>(null) }
    var savedUris by remember {
        mutableStateOf(prefs.getStringSet("saved_media", emptySet())?.toSet() ?: emptySet())
    }
    val infoSheetState = rememberSaveableMochiSheetState()
    val navigator = rememberMochiNavigator("home")

    val saveFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
            saveFolderUri = uri.toString()
            prefs.edit().putString("save_folder", saveFolderUri).apply()
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            folders = folders + uri.toString()
            prefs.edit().putStringSet(FOLDERS, folders).apply()
            onboardingPage = 2
        }
    }

    LaunchedEffect(folders) {
        media = withContext(Dispatchers.IO) {
            StatusRepository(context).scan(folders)
        }
    }

    MochiIosTheme(isDark = darkMode, glass = true, blur = true) {
        when (onboardingPage) {
            0 -> WelcomePage(onContinue = { onboardingPage = 1 })
            1 -> AccessPage(onChooseFolder = { folderPicker.launch(null) })
            else -> MochiNavHost(
                navigator = navigator,
                modifier = Modifier.fillMaxSize(),
                predictiveBack = true,
            ) { route ->
                when (route) {
                    "detail" -> {
                        val active = selectedMedia
                        if (active != null) {
                            val visible = filteredMedia(media, selectedTab, savedUris)
                            val index = visible.indexOfFirst { it.uri == active.uri }.coerceAtLeast(0)
                            Box(Modifier.fillMaxSize().mochiSheetBackdrop(infoSheetState)) {
                            MediaDetailPage(
                                media = active,
                                onBack = { navigator.pop() },
                                onNext = { delta ->
                                    val next = (index + delta).coerceIn(0, visible.lastIndex.coerceAtLeast(0))
                                    visible.getOrNull(next)?.let { selectedMedia = it }
                                },
                                onDownload = {
                                    runCatching {
                                        saveFolderUri?.let { MediaActions.saveToTree(context, active, Uri.parse(it)) }
                                            ?: MediaActions.saveToGallery(context, active)
                                    }.onSuccess {
                                        Toast.makeText(context, "Saved to selected location", Toast.LENGTH_SHORT).show()
                                    }.onFailure {
                                        Toast.makeText(context, "Could not save this status", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onShare = { MediaActions.share(context, active) },
                                onRepost = { MediaActions.share(context, active, whatsappOnly = true) },
                                onInfo = { infoSheetState.show() },
                                onSave = {
                                    savedUris = if (active.uri.toString() in savedUris) {
                                        savedUris - active.uri.toString()
                                    } else {
                                        savedUris + active.uri.toString()
                                    }
                                    prefs.edit().putStringSet("saved_media", savedUris).apply()
                                },
                                isSaved = active.uri.toString() in savedUris,
                            )
                            }
                            MochiSheet(
                                state = infoSheetState,
                                onDismiss = { },
                            ) {
                                Column(
                                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(active.name, style = ui.feice.mochi.theme.MochiTheme.textStyles.headlineSmall)
                                    Text("Date and time")
                                    Text(DateFormat.getDateTimeInstance().format(Date(active.modifiedAt)))
                                    Text("File size")
                                    Text(formatBytes(active.size))
                                    Text(active.mimeType)
                                }
                            }
                        }
                    }
                    "about" -> AboutPage(onBack = { navigator.pop() })
                    else -> StatusHome(
                        media = filteredMedia(media, selectedTab, savedUris),
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it },
                        columns = columns,
                        onColumnsChanged = { columns = it },
                        onOpen = {
                            selectedMedia = it
                            navigator.push("detail")
                        },
                        onAddFolder = { folderPicker.launch(null) },
                        darkMode = darkMode,
                        onDarkModeChanged = {
                            darkMode = it
                            prefs.edit().putBoolean("dark_mode", it).apply()
                        },
                        onAbout = { navigator.push("about") },
                        folderCount = folders.size,
                        saveFolder = saveFolderUri,
                        onChooseSaveFolder = { saveFolderPicker.launch(null) },
                        onClearFolders = {
                            folders.forEach { raw ->
                                runCatching {
                                    context.contentResolver.releasePersistableUriPermission(
                                        Uri.parse(raw),
                                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                                    )
                                }
                            }
                            folders = emptySet()
                            prefs.edit().remove(FOLDERS).apply()
                            onboardingPage = 1
                        },
                    )
                }
            }
        }
    }
}

private fun filteredMedia(
    all: List<StatusMedia>,
    tab: Int,
    saved: Set<String>,
): List<StatusMedia> = when (tab) {
    1 -> all.filterNot { it.isVideo }
    2 -> all.filter { it.isVideo }
    3 -> all.filter { it.uri.toString() in saved }
    else -> all
}

@Composable
private fun WelcomePage(onContinue: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("Hello.", style = ui.feice.mochi.theme.MochiTheme.textStyles.displayLarge)
            Text("A quieter place for the moments shared with you.")
        }
        MochiButton(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
            Text("Continue")
        }
    }
}

@Composable
private fun AccessPage(onChooseFolder: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("Your statuses.", style = ui.feice.mochi.theme.MochiTheme.textStyles.headlineLarge)
            Text("Choose the WhatsApp Statuses folder to view images and videos saved on this device. Your media stays local.")
            Text("You can add WhatsApp Business or a cloned WhatsApp folder later in Settings.")
        }
        MochiButton(onClick = onChooseFolder, modifier = Modifier.fillMaxWidth()) {
            Text("Choose status folder")
        }
    }
}

@Composable
private fun StatusHome(
    media: List<StatusMedia>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    columns: Int,
    onColumnsChanged: (Int) -> Unit,
    onOpen: (StatusMedia) -> Unit,
    onAddFolder: () -> Unit,
    darkMode: Boolean,
    onDarkModeChanged: (Boolean) -> Unit,
    onAbout: () -> Unit,
    folderCount: Int,
    saveFolder: String?,
    onChooseSaveFolder: () -> Unit,
    onClearFolders: () -> Unit,
) {
    val backdrop = rememberMochiBackdrop()
    val tabItems = remember {
        persistentListOf(
            MochiTabItem("All", icon = { tint -> MochiLucideIcon("layout-grid", tint = tint) }),
            MochiTabItem("Images", icon = { tint -> MochiLucideIcon("image", tint = tint) }),
            MochiTabItem("Videos", icon = { tint -> MochiLucideIcon("video", tint = tint) }),
            MochiTabItem("Saved", icon = { tint -> MochiLucideIcon("bookmark", tint = tint) }),
            MochiTabItem("Settings", icon = { tint -> MochiLucideIcon("settings", tint = tint) }),
        )
    }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize()
                .mochiBackdropSource(backdrop)
                .padding(horizontal = 20.dp)
                .padding(top = 26.dp, bottom = 96.dp),
        ) {
            AnimatedContent(targetState = selectedTab, transitionSpec = {
                (androidx.compose.animation.fadeIn(spring()) + androidx.compose.animation.slideInVertically { it / 12 }) togetherWith
                    (androidx.compose.animation.fadeOut(spring()) + androidx.compose.animation.slideOutVertically { -it / 12 })
            }, label = "tab-content") { page ->
                when (page) {
                    4 -> SettingsPage(
                        darkMode = darkMode,
                        onDarkModeChanged = onDarkModeChanged,
                        folderCount = folderCount,
                        saveFolder = saveFolder,
                        onChooseSaveFolder = onChooseSaveFolder,
                        onAddFolder = onAddFolder,
                        onClearFolders = onClearFolders,
                        onAbout = onAbout,
                    )
                    else -> GalleryPage(
                        title = listOf("All", "Images", "Videos", "Saved")[page],
                        media = media,
                        columns = columns,
                        onColumnsChanged = onColumnsChanged,
                        onOpen = onOpen,
                    )
                }
            }
        }
        CompositionLocalProvider(LocalMochiBackdrop provides backdrop) {
            MochiTabBar(
                selectedIndex = selectedTab,
                onSelect = onTabSelected,
                items = tabItems,
                behavior = MochiTabBarDefaults.iconOnlyBehavior(),
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 18.dp, vertical = 12.dp),
                backdrop = backdrop,
            )
        }
    }
}

@Composable
private fun GalleryPage(
    title: String,
    media: List<StatusMedia>,
    columns: Int,
    onColumnsChanged: (Int) -> Unit,
    onOpen: (StatusMedia) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Text(title, style = ui.feice.mochi.theme.MochiTheme.textStyles.headlineLarge)
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${media.size} items", modifier = Modifier.weight(1f))
            (2..6).forEach { count ->
                Text(
                    count.toString(),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onColumnsChanged(count) }
                        .background(if (count == columns) Color.Gray.copy(alpha = 0.28f) else Color.Transparent)
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (media.isEmpty()) {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("No statuses found")
                Text("Choose a WhatsApp Media or .Statuses folder in Settings.")
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                items(media, key = { it.uri.toString() }) { item ->
                    StatusTile(item = item, onClick = { onOpen(item) })
                }
            }
        }
    }
}

@Composable
private fun StatusTile(item: StatusMedia, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF202124)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (!item.isVideo) {
            AsyncImage(
                model = item.uri,
                contentDescription = item.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
        } else {
            MochiLucideIcon("play", tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun SettingsPage(
    darkMode: Boolean,
    onDarkModeChanged: (Boolean) -> Unit,
    folderCount: Int,
    saveFolder: String?,
    onChooseSaveFolder: () -> Unit,
    onAddFolder: () -> Unit,
    onClearFolders: () -> Unit,
    onAbout: () -> Unit,
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Text("Settings", style = ui.feice.mochi.theme.MochiTheme.textStyles.headlineLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Dark appearance")
                Text("Use the iOS-style dark palette")
            }
            MochiSwitch(checked = darkMode, onCheckedChange = onDarkModeChanged)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Status folders")
            Text("$folderCount folder(s) connected")
            Text("Save location: " + (saveFolder ?: "DCIM / Status Saver"))
            MochiButton(onClick = onChooseSaveFolder, modifier = Modifier.fillMaxWidth()) { Text("Choose save location") }
            MochiButton(onClick = onAddFolder, modifier = Modifier.fillMaxWidth()) {
                Text("Add WhatsApp / Business / cloned folder")
            }
            MochiButton(onClick = onClearFolders, modifier = Modifier.fillMaxWidth()) {
                Text("Reset folder access")
            }
        }
        MochiButton(onClick = onAbout, modifier = Modifier.fillMaxWidth()) {
            Text("About Status")
        }
    }
}

@Composable
private fun AboutPage(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text("About", style = ui.feice.mochi.theme.MochiTheme.textStyles.headlineLarge)
        Text("Status is a local WhatsApp media viewer. It reads only folders you explicitly choose and never uploads your media.")
        Text("Built with Mochi Compose 0.7.0 and AndroidX Media3.")
        MochiButton(onClick = onBack) { Text("Done") }
    }
}

@Composable
private fun MediaDetailPage(
    media: StatusMedia,
    onBack: () -> Unit,
    onNext: (Int) -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onRepost: () -> Unit,
    onInfo: () -> Unit,
    onSave: () -> Unit,
    isSaved: Boolean,
) {
    var drag by remember { mutableFloatStateOf(0f) }
    val backdrop = rememberMochiBackdrop()
    Column(Modifier.fillMaxSize().background(Color.Black).mochiBackdropSource(backdrop)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MochiButton(onClick = onBack) { MochiLucideIcon("chevron-left") }
            Text(media.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            MochiButton(onClick = onSave) {
                MochiLucideIcon(if (isSaved) "bookmark-check" else "bookmark")
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (media.isVideo) {
                StatusVideoPlayer(media)
            } else {
                var zoom by remember(media.uri) { mutableFloatStateOf(1f) }
                val zoomState = rememberTransformableState { zoomChange, _, _ ->
                    zoom = (zoom * zoomChange).coerceIn(1f, 5f)
                }
                AsyncImage(
                    model = media.uri,
                    contentDescription = media.name,
                    modifier = Modifier.fillMaxSize().graphicsLayerCompat(zoom).transformable(zoomState).pointerInput(media.uri) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { _, amount -> drag += amount },
                            onDragEnd = {
                                if (drag < -70f) onNext(1)
                                if (drag > 70f) onNext(-1)
                                drag = 0f
                            },
                            onDragCancel = { drag = 0f },
                        )
                    },
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                )
            }
        }
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            MochiGlassCapsule(
                backdrop = backdrop,
                modifier = Modifier.wrapContentWidth(),
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MochiBarIconButton(onClick = onDownload) { MochiLucideIcon("download") }
                    MochiBarIconButton(onClick = onRepost) { MochiLucideIcon("message-circle") }
                    MochiBarIconButton(onClick = onShare) { MochiLucideIcon("share-2") }
                    MochiBarIconButton(onClick = onInfo) { MochiLucideIcon("info") }
                }
            }
        }
    }
}

private fun Modifier.graphicsLayerCompat(scale: Float): Modifier =
    this.then(Modifier.graphicsLayer { scaleX = scale; scaleY = scale })

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000 -> "${"%.1f".format(bytes / 1_000_000f)} MB"
    bytes >= 1_000 -> "${"%.1f".format(bytes / 1_000f)} KB"
    else -> "$bytes B"
}
