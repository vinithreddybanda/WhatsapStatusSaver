package com.vinithreddybanda.statussaver

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.spring
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.calculateZoom
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.vinithreddybanda.statussaver.data.MediaActions
import com.vinithreddybanda.statussaver.data.StatusMedia
import com.vinithreddybanda.statussaver.data.StatusRepository
import java.text.DateFormat
import java.util.Date
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiSheet
import ui.feice.mochi.basic.MochiTabBar
import ui.feice.mochi.basic.MochiTabBarDefaults
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.mochiSheetBackdrop
import ui.feice.mochi.basic.rememberSaveableMochiSheetState
import ui.feice.mochi.effect.glass.LocalMochiBackdrop
import ui.feice.mochi.effect.glass.MochiGlassCapsule
import ui.feice.mochi.effect.glass.mochiBackdropSource
import ui.feice.mochi.effect.glass.rememberMochiBackdrop
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.ios.MochiIosTheme
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiNavHost
import ui.feice.mochi.navigation.mochiNavSource
import ui.feice.mochi.navigation.rememberMochiNavigator
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.defaultTextStyles
import ui.feice.mochi.theme.MochiTextStyles
import ui.feice.mochi.theme.emphasized

private const val PREFS = "status_saver"
private const val FOLDERS = "status_folders"

private val GeistFamily = FontFamily(
    Font(R.font.geist, weight = FontWeight.W100),
    Font(R.font.geist, weight = FontWeight.W200),
    Font(R.font.geist, weight = FontWeight.W300),
    Font(R.font.geist, weight = FontWeight.W400),
    Font(R.font.geist, weight = FontWeight.W500),
    Font(R.font.geist, weight = FontWeight.W600),
    Font(R.font.geist, weight = FontWeight.W700),
    Font(R.font.geist, weight = FontWeight.W800),
    Font(R.font.geist, weight = FontWeight.W900),
)

private fun geistTextStyles(): MochiTextStyles {
    val base = defaultTextStyles()
    fun TextStyle.geist() = copy(fontFamily = GeistFamily)
    return base.copy(
        displayLarge = base.displayLarge.geist(),
        displayMedium = base.displayMedium.geist(),
        displaySmall = base.displaySmall.geist(),
        headlineLarge = base.headlineLarge.geist(),
        headlineMedium = base.headlineMedium.geist(),
        headlineSmall = base.headlineSmall.geist(),
        titleLarge = base.titleLarge.geist(),
        titleMedium = base.titleMedium.geist(),
        titleSmall = base.titleSmall.geist(),
        bodyLarge = base.bodyLarge.geist(),
        bodyMedium = base.bodyMedium.geist(),
        bodySmall = base.bodySmall.geist(),
        labelLarge = base.labelLarge.geist(),
        labelMedium = base.labelMedium.geist(),
        labelSmall = base.labelSmall.geist(),
        largeTitle = base.largeTitle.geist(),
        navTitle = base.navTitle.geist(),
        body = base.body.geist(),
        subhead = base.subhead.geist(),
        footnote = base.footnote.geist(),
    )
}

@Composable
fun StatusSaverApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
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
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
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

    MochiIosTheme(
        isDark = darkMode,
        glass = true,
        blur = true,
        textStyles = geistTextStyles(),
    ) {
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
                                            saveFolderUri?.let {
                                                MediaActions.saveToTree(context, active, Uri.parse(it))
                                            } ?: MediaActions.saveToGallery(context, active)
                                        }.onSuccess {
                                            Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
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
                            MochiSheet(state = infoSheetState, onDismiss = {}) {
                                Column(
                                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 22.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(active.name, style = MochiTheme.textStyles.titleLarge.emphasized())
                                    Text(
                                        DateFormat.getDateTimeInstance().format(Date(active.modifiedAt)),
                                        style = MochiTheme.textStyles.bodyMedium,
                                        color = MochiTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        formatBytes(active.size) + "  ·  " + active.mimeType,
                                        style = MochiTheme.textStyles.footnote,
                                        color = MochiTheme.colorScheme.onSurfaceVariant,
                                    )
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
                            navigator.push("detail", from = it.uri.toString())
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
    val scroll = rememberScrollState()
    BoxWithConstraints(
        Modifier.fillMaxSize().background(MochiDefaults.groupedBackground()).systemBarsPadding(),
    ) {
        Column(
            Modifier.fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(scroll)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            HandwrittenHello(
                color = MochiTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth().height(112.dp),
            )
            Spacer(Modifier.height(22.dp))
            Text(
                "Keep the moments.",
                style = MochiTheme.textStyles.largeTitle,
                color = MochiTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Your WhatsApp photos and videos, together in one quiet place.",
                style = MochiTheme.textStyles.bodyLarge,
                color = MochiTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(34.dp))
            MochiButton(onClick = onContinue, modifier = Modifier.fillMaxWidth(), minHeight = 54.dp) {
                Text("Continue")
            }
        }
    }
}

@Composable
private fun AccessPage(onChooseFolder: () -> Unit) {
    Column(
        Modifier.fillMaxSize()
            .background(MochiDefaults.groupedBackground())
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Your statuses.", style = MochiTheme.textStyles.largeTitle)
        Spacer(Modifier.height(10.dp))
        Text(
            "Choose the WhatsApp Media folder that contains .Statuses. Access stays on this device and can be changed later.",
            style = MochiTheme.textStyles.bodyLarge,
            color = MochiTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(28.dp))
        MochiListSection {
            MochiListRow(
                "WhatsApp",
                subtitle = "Images and videos from your status folder",
                leading = { MochiLucideIcon("message-circle", modifier = Modifier.size(22.dp)) },
            )
            MochiListRow(
                "Business and cloned apps",
                subtitle = "Additional folders can be added later in Settings",
                leading = { MochiLucideIcon("folders", modifier = Modifier.size(22.dp)) },
            )
            MochiListRow(
                "Private by design",
                subtitle = "No uploads. No background scanning outside folders you select.",
                leading = { MochiLucideIcon("shield-check", modifier = Modifier.size(22.dp)) },
            )
        }
        Spacer(Modifier.height(28.dp))
        MochiButton(onClick = onChooseFolder, modifier = Modifier.fillMaxWidth(), minHeight = 54.dp) {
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
    Box(
        Modifier.fillMaxSize()
            .background(MochiDefaults.groupedBackground())
            .mochiBackdropSource(backdrop),
    ) {
        Column(
            Modifier.fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(spring(dampingRatio = 0.9f, stiffness = 360f)) +
                        slideInHorizontally { it / 18 }) togetherWith
                        (fadeOut(spring(dampingRatio = 1f, stiffness = 420f)) +
                            slideOutHorizontally { -it / 24 })
                },
                label = "main-content",
            ) { page ->
                if (page == 4) {
                    SettingsPage(
                        darkMode = darkMode,
                        onDarkModeChanged = onDarkModeChanged,
                        folderCount = folderCount,
                        saveFolder = saveFolder,
                        onChooseSaveFolder = onChooseSaveFolder,
                        onAddFolder = onAddFolder,
                        onClearFolders = onClearFolders,
                        onAbout = onAbout,
                    )
                } else {
                    GalleryPage(
                        title = listOf("All statuses", "Images", "Videos", "Saved")[page],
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
                modifier = Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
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
        Row(
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MochiTheme.textStyles.largeTitle, modifier = Modifier.weight(1f))
            Text(
                media.size.toString(),
                style = MochiTheme.textStyles.bodyMedium,
                color = MochiTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        if (media.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MochiLucideIcon(
                        "images",
                        modifier = Modifier.size(34.dp),
                        tint = MochiTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text("No statuses found", style = MochiTheme.textStyles.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Choose a WhatsApp Media or .Statuses folder in Settings.",
                        style = MochiTheme.textStyles.bodyMedium,
                        color = MochiTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize()
                    .pointerInput(columns) {
                        var accumulatedZoom = 1f
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                if (event.changes.count { it.pressed } >= 2) {
                                    accumulatedZoom *= event.calculateZoom()
                                    if (accumulatedZoom > 1.16f) {
                                        onColumnsChanged((columns - 1).coerceAtLeast(2))
                                        accumulatedZoom = 1f
                                    } else if (accumulatedZoom < 0.86f) {
                                        onColumnsChanged((columns + 1).coerceAtMost(6))
                                        accumulatedZoom = 1f
                                    }
                                    event.changes.forEach { it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                contentPadding = PaddingValues(bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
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
    val key = item.uri.toString()
    Box(
        Modifier.fillMaxWidth()
            .aspectRatio(0.78f)
            .mochiNavSource(
                key = key,
                cornerRadius = 16.dp,
                color = MochiTheme.colorScheme.surfaceVariant,
            )
            .clip(MochiRoundedRectangle(16.dp))
            .background(MochiTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (!item.isVideo) {
            AsyncImage(
                model = item.uri,
                contentDescription = item.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                MochiLucideIcon("play", tint = Color.White, modifier = Modifier.size(30.dp))
            }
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
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Text("Settings", style = MochiTheme.textStyles.largeTitle)
        MochiListSection {
            MochiListRow(
                "Dark appearance",
                subtitle = "Use the dark iOS appearance",
                trailing = {
                    ui.feice.mochi.basic.MochiSwitch(
                        checked = darkMode,
                        onCheckedChange = onDarkModeChanged,
                    )
                },
            )
        }
        MochiListSection {
            MochiListRow(
                "Status folders",
                subtitle = "$folderCount connected",
                trailing = {
                    MochiBarIconButton(onClick = onAddFolder) {
                        MochiLucideIcon("folder-plus")
                    }
                },
            )
            MochiListRow(
                "Save destination",
                subtitle = saveFolder?.let { "Custom folder selected" } ?: "DCIM / Status Saver",
                trailing = {
                    MochiBarIconButton(onClick = onChooseSaveFolder) {
                        MochiLucideIcon("folder")
                    }
                },
            )
        }
        MochiButton(onClick = onClearFolders, modifier = Modifier.fillMaxWidth()) {
            Text("Reset folder access")
        }
        MochiButton(onClick = onAbout, modifier = Modifier.fillMaxWidth()) {
            Text("About Status Saver")
        }
    }
}

@Composable
private fun AboutPage(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text("About", style = MochiTheme.textStyles.largeTitle)
        Text(
            "Status Saver reads only the folders you choose. Your media stays on this device.",
            style = MochiTheme.textStyles.bodyLarge,
            color = MochiTheme.colorScheme.onSurfaceVariant,
        )
        MochiListSection {
            MochiListRow("Interface", value = "Mochi Compose 0.7.0")
            MochiListRow("Playback", value = "AndroidX Media3")
            MochiListRow("Typeface", value = "Geist Sans")
        }
        Spacer(Modifier.weight(1f))
        MochiButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Done")
        }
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
    Box(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .mochiBackdropSource(backdrop),
    ) {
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
                modifier = Modifier.fillMaxSize()
                    .graphicsLayer { scaleX = zoom; scaleY = zoom }
                    .transformable(zoomState)
                    .pointerInput(media.uri, zoom) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { _, amount -> if (zoom <= 1.02f) drag += amount },
                            onDragEnd = {
                                if (zoom <= 1.02f) {
                                    if (drag < -70f) onNext(1)
                                    if (drag > 70f) onNext(-1)
                                }
                                drag = 0f
                            },
                            onDragCancel = { drag = 0f },
                        )
                    },
                contentScale = ContentScale.Fit,
            )
        }

        CompositionLocalProvider(LocalMochiBackdrop provides backdrop) {
            MochiGlassCapsule(
                backdrop = backdrop,
                modifier = Modifier.align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 16.dp, top = 10.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MochiBarIconButton(onClick = onBack) { MochiLucideIcon("chevron-left") }
                    Text(
                        media.name,
                        modifier = Modifier.widthIn(max = 180.dp).padding(horizontal = 6.dp),
                        style = MochiTheme.textStyles.bodyMedium.emphasized(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Color.White,
                    )
                    MochiBarIconButton(onClick = onSave) {
                        MochiLucideIcon(if (isSaved) "bookmark-check" else "bookmark")
                    }
                }
            }

            Column(
                Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MochiGlassCapsule(backdrop = backdrop, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                    ) {
                        Text(
                            media.name,
                            style = MochiTheme.textStyles.titleMedium.emphasized(),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            DateFormat.getDateTimeInstance().format(Date(media.modifiedAt)) +
                                "  ·  " + formatBytes(media.size),
                            style = MochiTheme.textStyles.footnote,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                }
                MochiGlassCapsule(backdrop = backdrop, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Row(
                        Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000 -> "${"%.1f".format(bytes / 1_000_000f)} MB"
    bytes >= 1_000 -> "${"%.1f".format(bytes / 1_000f)} KB"
    else -> "$bytes B"
}
