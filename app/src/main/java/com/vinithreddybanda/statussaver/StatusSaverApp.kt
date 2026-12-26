package com.vinithreddybanda.statussaver

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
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
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiBarGroupItem
import ui.feice.mochi.basic.MochiContextMenu
import ui.feice.mochi.basic.MochiFloatingToolbar
import ui.feice.mochi.basic.MochiItem
import ui.feice.mochi.basic.MochiShareAction
import ui.feice.mochi.basic.MochiSharePreview
import ui.feice.mochi.basic.MochiShareSheet
import ui.feice.mochi.basic.MochiShareTarget
import ui.feice.mochi.basic.MochiTooltip
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiSheet
import ui.feice.mochi.basic.MochiTabBarDefaults
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.mochiSheetBackdrop
import ui.feice.mochi.basic.rememberSaveableMochiSheetState
import ui.feice.mochi.theme.MochiGlass
import ui.feice.mochi.theme.MochiGlassStyle
import ui.feice.mochi.effect.content.MochiBlurText
import ui.feice.mochi.effect.elastic.mochiPressDeform
import ui.feice.mochi.effect.glass.LocalMochiBackdrop
import ui.feice.mochi.effect.glass.MochiGlassCapsule
import ui.feice.mochi.effect.glass.mochiBackdropSource
import ui.feice.mochi.effect.glass.rememberMochiBackdrop
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.icons.LocalMochiIconStyle
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.ios.MochiIosTheme
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiNavHost
import ui.feice.mochi.navigation.MochiPageTransition
import ui.feice.mochi.navigation.MochiTabScaffold
import ui.feice.mochi.navigation.MochiLazyCompactTitleScaffold
import ui.feice.mochi.navigation.MochiLazyLargeTitleScaffold
import ui.feice.mochi.navigation.rememberMochiTabScaffoldState
import ui.feice.mochi.navigation.mochiNavSource
import ui.feice.mochi.navigation.mochiNavSharedElement
import ui.feice.mochi.navigation.rememberMochiNavigator
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiMaterials
import ui.feice.mochi.theme.MochiScrollEdge
import ui.feice.mochi.theme.MochiTopBarStyle
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.defaultTextStyles
import ui.feice.mochi.theme.MochiTextStyles
import ui.feice.mochi.theme.LocalMochiSymbolWeight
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
    fun TextStyle.geist() = copy(fontFamily = GeistFamily, fontWeight = FontWeight.Bold)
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
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val systemDark = isSystemInDarkTheme()
    var folders by remember {
        mutableStateOf(prefs.getStringSet(FOLDERS, emptySet())?.toSet() ?: emptySet())
    }
    var darkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode", systemDark)) }
    var followSystem by remember { mutableStateOf(!prefs.contains("dark_mode")) }
    var saveFolderUri by remember { mutableStateOf(prefs.getString("save_folder", null)) }
    var hasStorageAccess by remember { mutableStateOf(checkStorageAccess(context)) }
    var onboardingPage by remember { mutableIntStateOf(if (hasStorageAccess) 2 else 0) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasStorageAccess = checkStorageAccess(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    var columns by remember { mutableIntStateOf(3) }
    var media by remember { mutableStateOf<List<StatusMedia>>(emptyList()) }
    var selectedMedia by remember { mutableStateOf<StatusMedia?>(null) }
    var selectedSourceKey by remember { mutableStateOf<String?>(null) }
    var savedUris by remember {
        mutableStateOf(prefs.getStringSet("saved_media", emptySet())?.toSet() ?: emptySet())
    }
    val infoSheetState = rememberSaveableMochiSheetState()
    val navigator = rememberMochiNavigator("home")

    val storageSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        hasStorageAccess = checkStorageAccess(context)
        if (hasStorageAccess) onboardingPage = 2
    }
    val legacyStorageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasStorageAccess = granted
        if (granted) onboardingPage = 2
    }
    val requestStorageAccess = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            try {
                storageSettingsLauncher.launch(intent)
            } catch (_: Exception) {
                try {
                    storageSettingsLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                } catch (_: Exception) {
                    Toast.makeText(context, "Open app settings to allow file access", Toast.LENGTH_LONG).show()
                }
            }
        } else {
            legacyStorageLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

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

    LaunchedEffect(folders, hasStorageAccess) {
        media = withContext(Dispatchers.IO) {
            StatusRepository(context).scan(folders)
        }
    }

    val frosted = remember { MochiGlass(style = MochiGlassStyle.Frosted) }
    MochiIosTheme(
        isDark = if (followSystem) isSystemInDarkTheme() else darkMode,
        pureBlackDark = true,
        glass = true,
        blur = true,
        glassMaterial = frosted,
        materials = MochiMaterials(
            // The progressive metaball tab bar stays solid; all floating controls and sheets use Frosted.
            bar = null,
            scrollEdge = MochiScrollEdge.of(MochiTopBarStyle.Frosted),
            control = frosted,
            menu = frosted,
            alert = frosted,
            sheet = frosted,
        ),
        textStyles = geistTextStyles(),
    ) {
        CompositionLocalProvider(
            LocalMochiIconStyle provides MochiIconStyle.Filled,
            LocalMochiSymbolWeight provides FontWeight.SemiBold,
        ) {
        when (onboardingPage) {
            0 -> WelcomePage(onContinue = { onboardingPage = 1 })
            1 -> AccessPage(onChooseFolder = { requestStorageAccess() })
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
                            val sourceKey = selectedSourceKey ?: "detail:${active.uri}"
                            val coverKey = "$sourceKey:cover"
                            Box(Modifier.fillMaxSize().mochiSheetBackdrop(infoSheetState)) {
                                MediaDetailPage(
                                    media = active,
                                    coverKey = coverKey,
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
                        onRefresh = {
                            media = withContext(Dispatchers.IO) {
                                StatusRepository(context).scan(folders)
                            }
                        },
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it },
                        columns = columns,
                        onColumnsChanged = { columns = it },
                        onOpen = { item, sourceKey ->
                            selectedMedia = item
                            selectedSourceKey = sourceKey
                            navigator.push("detail", MochiPageTransition.IosZoom, from = sourceKey)
                        },
                        onAddFolder = { folderPicker.launch(null) },
                        darkMode = if (followSystem) systemDark else darkMode,
                        followSystem = followSystem,
                        onFollowSystemChanged = {
                            followSystem = it
                            if (it) prefs.edit().remove("dark_mode").apply()
                            else prefs.edit().putBoolean("dark_mode", darkMode).apply()
                        },
                        onDarkModeChanged = {
                            darkMode = it
                            followSystem = false
                            prefs.edit().putBoolean("dark_mode", it).apply()
                        },
                        onAbout = { navigator.push("about", MochiPageTransition.IosZoom) },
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
        Modifier.fillMaxSize()
            .background(MochiDefaults.groupedBackground())
            .systemBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val scroll = rememberScrollState()
            Column(
                Modifier.fillMaxSize()
                    .verticalScroll(scroll)
                    .heightIn(min = maxHeight)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                HandwrittenHello(
                    color = MochiTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().height(96.dp),
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    "Keep the moments.",
                    style = MochiTheme.textStyles.titleLarge.emphasized(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Your WhatsApp photos and videos, together in one quiet place.",
                    style = MochiTheme.textStyles.bodyLarge.copy(textAlign = TextAlign.Center),
                    color = MochiTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        MochiButton(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            minHeight = 54.dp,
        ) {
            Text("Continue", style = MochiTheme.textStyles.bodyLarge.emphasized())
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AccessPage(onChooseFolder: () -> Unit) {
    MochiLazyLargeTitleScaffold(title = "Storage access") {
        item {
            Text(
                "Allow access to shared storage so Status Saver can find WhatsApp and WhatsApp Business status media in their standard folders. Android will show its system permission screen.",
                style = MochiTheme.textStyles.bodyLarge,
                color = MochiTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            MochiListSection(header = "Folder access") {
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
        }
        item {
            MochiButton(
                onClick = onChooseFolder,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 54.dp,
            ) {
                Text("Grant storage access")
            }
        }
    }
}

@Composable
private fun StatusHome(
    media: List<StatusMedia>,
    onRefresh: suspend () -> Unit,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    columns: Int,
    onColumnsChanged: (Int) -> Unit,
    onOpen: (StatusMedia, String) -> Unit,
    onAddFolder: () -> Unit,
    darkMode: Boolean,
    followSystem: Boolean,
    onFollowSystemChanged: (Boolean) -> Unit,
    onDarkModeChanged: (Boolean) -> Unit,
    onAbout: () -> Unit,
    folderCount: Int,
    saveFolder: String?,
    onChooseSaveFolder: () -> Unit,
    onClearFolders: () -> Unit,
) {
    val tabState = rememberMochiTabScaffoldState()
    val tabItems = remember {
        persistentListOf(
            MochiTabItem("All", icon = { tint -> MochiLucideIcon("layout-grid", tint = tint) }),
            MochiTabItem("Images", icon = { tint -> MochiLucideIcon("image", tint = tint) }),
            MochiTabItem("Videos", icon = { tint -> MochiLucideIcon("video", tint = tint) }),
            MochiTabItem("Saved", icon = { tint -> MochiLucideIcon("bookmark", tint = tint) }),
            MochiTabItem("Settings", icon = { tint -> MochiLucideIcon("settings", tint = tint) }),
        )
    }

    LaunchedEffect(selectedTab) { tabState.select(selectedTab) }

    MochiTabScaffold(
        items = tabItems,
        state = tabState,
        onSelect = onTabSelected,
        behavior = MochiTabBarDefaults.iconOnlyBehavior(),
        colors = MochiTabBarDefaults.colors(
            selectedContent = MochiTheme.colorScheme.onSurface,
            content = MochiTheme.colorScheme.onSurfaceVariant,
        ),
        background = MochiDefaults.groupedBackground(),
        collapseOnScroll = true,
        swipeBetweenTabs = true,
        modifier = Modifier.fillMaxSize(),
    ) { page ->
        if (page == 4) {
            SettingsPage(
                darkMode = darkMode,
                followSystem = followSystem,
                onFollowSystemChanged = onFollowSystemChanged,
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
                onRefresh = onRefresh,
                columns = columns,
                onColumnsChanged = onColumnsChanged,
                onOpen = onOpen,
                onAddFolder = onAddFolder,
            )
        }
    }
}
@Composable
private fun GalleryPage(
    title: String,
    media: List<StatusMedia>,
    onRefresh: suspend () -> Unit,
    columns: Int,
    onColumnsChanged: (Int) -> Unit,
    onOpen: (StatusMedia, String) -> Unit,
    onAddFolder: () -> Unit,
) {
    val currentColumns by rememberUpdatedState(columns)
    val rows = remember(media, columns) { media.chunked(columns) }
    MochiLazyLargeTitleScaffold(
        title = title,
        modifier = Modifier.fillMaxSize().pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                val startingColumns = currentColumns
                var accumulatedZoom = 1f
                do {
                    val event = awaitPointerEvent()
                    if (event.changes.count { it.pressed } >= 2) {
                        accumulatedZoom *= event.calculateZoom()
                        val columnDelta = if (accumulatedZoom >= 1f) {
                            ((accumulatedZoom - 1f) * 3f).roundToInt()
                        } else {
                            -((1f / accumulatedZoom - 1f) * 3f).roundToInt()
                        }
                        onColumnsChanged((startingColumns - columnDelta).coerceIn(2, 6))
                        event.changes.forEach { it.consume() }
                    }
                } while (event.changes.any { it.pressed })
            }
        },
        actions = {
            MochiTooltip(text = "Add status folder") {
                ui.feice.mochi.basic.MochiBarIconButton(
                    onClick = onAddFolder,
                    navId = "status.home.add-folder",
                    contentKey = "folder-plus",
                ) {
                    MochiLucideIcon("folder-plus")
                }
            }
        },
        onRefresh = onRefresh,
    ) {
        if (media.isEmpty()) {
            item(key = "empty-statuses") {
                Box(
                    Modifier.fillMaxWidth().height(320.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MochiLucideIcon(
                            "images",
                            modifier = Modifier.size(34.dp),
                            tint = MochiTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        Text("No statuses found", style = MochiTheme.textStyles.titleLarge.emphasized())
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Choose a WhatsApp Media or .Statuses folder in Settings.",
                            style = MochiTheme.textStyles.bodyMedium,
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(rows, key = { row -> row.first().uri.toString() }) { row ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 1.5.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    row.forEach { item ->
                        val sourceKey = "${title}:${item.uri}"
                        StatusTile(
                            item = item,
                            sourceKey = sourceKey,
                            onClick = { onOpen(item, sourceKey) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusTile(item: StatusMedia, sourceKey: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val coverKey = "$sourceKey:cover"
    val tileShape = MochiRoundedRectangle(16.dp)
    val menuItems = remember(item) {
        persistentListOf(
            MochiItem(
                label = "Save",
                icon = { tint -> MochiLucideIcon("download", tint = tint) },
                onClick = { runCatching { MediaActions.saveToGallery(context, item) } },
            ),
            MochiItem(
                label = "Repost to WhatsApp",
                icon = { tint -> MochiLucideIcon("message-circle", tint = tint) },
                onClick = { MediaActions.share(context, item, whatsappOnly = true) },
            ),
            MochiItem(
                label = "Share",
                divider = true,
                icon = { tint -> MochiLucideIcon("share-2", tint = tint) },
                onClick = { MediaActions.share(context, item) },
            ),
        )
    }
    MochiContextMenu(
        items = menuItems,
        modifier = modifier,
        shape = MochiRoundedRectangle(16.dp),
        cornerRadius = 16.dp,
        previewCornerRadius = 24.dp,
        preview = {
            Box(
                Modifier.fillMaxWidth().heightIn(max = 520.dp),
                contentAlignment = Alignment.Center,
            ) {
                StatusThumbnail(
                    media = item,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp, max = 520.dp),
                    contentScale = ContentScale.Fit,
                )
            }
        },
    ) {
        Box(
            Modifier.fillMaxWidth()
                .aspectRatio(0.78f)
                .mochiNavSource(
                    key = sourceKey,
                    cornerRadius = 16.dp,
                    color = MochiTheme.colorScheme.surfaceVariant,
                )
                .mochiPressDeform()
                .clip(tileShape)
                .background(MochiTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            StatusThumbnail(
                media = item,
                modifier = Modifier.fillMaxSize().mochiNavSharedElement(coverKey, shape = tileShape),
                contentScale = ContentScale.Crop,
            )
            if (item.isVideo) {
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        .size(30.dp).background(Color.Black.copy(alpha = 0.48f), MochiRoundedRectangle(15.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    MochiLucideIcon("play", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
@Composable
private fun SettingsPage(
    darkMode: Boolean,
    followSystem: Boolean,
    onFollowSystemChanged: (Boolean) -> Unit,
    onDarkModeChanged: (Boolean) -> Unit,
    folderCount: Int,
    saveFolder: String?,
    onChooseSaveFolder: () -> Unit,
    onAddFolder: () -> Unit,
    onClearFolders: () -> Unit,
    onAbout: () -> Unit,
) {
    MochiLazyCompactTitleScaffold(title = "Settings") {
        item {
            MochiListSection(header = "Appearance") {
                MochiListRow(
                    "System appearance",
                    subtitle = "Follow the device light or dark setting",
                    trailing = {
                        ui.feice.mochi.basic.MochiSwitch(
                            checked = followSystem,
                            onCheckedChange = onFollowSystemChanged,
                        )
                    },
                )
                MochiListRow(
                    "Dark appearance",
                    subtitle = if (followSystem) "Controlled by system appearance" else "Use the pure-black dark palette",
                    trailing = {
                        ui.feice.mochi.basic.MochiSwitch(
                            checked = darkMode,
                            onCheckedChange = onDarkModeChanged,
                        )
                    },
                )
            }
        }
        item {
            MochiListSection(header = "Storage") {
                MochiListRow(
                    "Status folders",
                    subtitle = "$folderCount connected",
                    chevron = true,
                    onClick = onAddFolder,
                )
                MochiListRow(
                    "Save destination",
                    subtitle = saveFolder?.let { "Custom folder selected" } ?: "DCIM / Status Saver",
                    chevron = true,
                    onClick = onChooseSaveFolder,
                )
                MochiListRow(
                    "Reset folder access",
                    destructive = true,
                    onClick = onClearFolders,
                )
            }
        }
        item {
            MochiListSection(header = "About") {
                MochiListRow("Status Saver", subtitle = "Version and open-source information", chevron = true, onClick = onAbout)
            }
        }
    }
}

@Composable
private fun AboutPage(onBack: () -> Unit) {
    MochiLazyCompactTitleScaffold(
        title = "About",
        navigationIcon = {
            MochiBarIconButton(
                onClick = onBack,
                navId = "app.navigation.back",
                contentKey = "back",
            ) {
                MochiLucideIcon("chevron-left")
            }
        },
    ) {
        item {
            Text(
                "Status Saver reads only the folders you choose. Your media stays on this device.",
                style = MochiTheme.textStyles.bodyLarge,
                color = MochiTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            MochiListSection(header = "Built with") {
                MochiListRow("Interface", value = "Mochi Compose 0.7.0")
                MochiListRow("Playback", value = "AndroidX Media3")
                MochiListRow("Typeface", value = "Geist Sans")
            }
        }
    }
}

@Composable
private fun MediaDetailPage(
    media: StatusMedia,
    coverKey: String,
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
    val shareSheetState = rememberSaveableMochiSheetState()
    Box(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .mochiBackdropSource(backdrop)
            .mochiSheetBackdrop(shareSheetState),
    ) {
        if (media.isVideo) {
            Box(
                Modifier.fillMaxSize().mochiNavSharedElement(
                    coverKey,
                    shape = MochiRoundedRectangle(16.dp),
                ),
            ) {
                StatusVideoPlayer(media)
            }
        } else {
            var zoom by remember(media.uri) { mutableFloatStateOf(1f) }
            val zoomState = rememberTransformableState { zoomChange, _, _ ->
                zoom = (zoom * zoomChange).coerceIn(1f, 5f)
            }
            AsyncImage(
                model = media.uri,
                contentDescription = media.name,
                modifier = Modifier.fillMaxSize()
                    .mochiNavSharedElement(coverKey, shape = MochiRoundedRectangle(16.dp))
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

        Box(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().height(148.dp)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent))),
        )
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(260.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)))),
        )

        CompositionLocalProvider(LocalMochiBackdrop provides backdrop) {
            MochiGlassCapsule(
                backdrop = backdrop,
                modifier = Modifier.align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 16.dp, top = 10.dp),
                material = MochiTheme.materials.controlGlass,
            ) {
                Row(
                    Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MochiTooltip(text = "Back") {
                        MochiBarIconButton(
                            onClick = onBack,
                            navId = "app.navigation.back",
                            contentKey = "back",
                        ) { MochiLucideIcon("chevron-left") }
                    }
                    MochiBlurText(
                        text = media.name,
                        modifier = Modifier.widthIn(max = 180.dp).padding(horizontal = 6.dp),
                        style = MochiTheme.textStyles.bodyMedium.emphasized(),
                        maxLines = 1,
                        color = Color.White,
                    )
                    MochiTooltip(text = if (isSaved) "Remove from saved" else "Save") {
                        MochiBarIconButton(
                            onClick = onSave,
                            navId = "media.viewer.save",
                            contentKey = "bookmark",
                        ) {
                            MochiLucideIcon(if (isSaved) "bookmark-check" else "bookmark")
                        }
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
                MochiGlassCapsule(
                    backdrop = backdrop,
                    modifier = Modifier.fillMaxWidth(),
                    material = MochiTheme.materials.controlGlass,
                ) {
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
                MochiFloatingToolbar(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    MochiTooltip(text = "Save to gallery") {
                        MochiBarGroupItem(onClick = onDownload) { MochiLucideIcon("download") }
                    }
                    MochiTooltip(text = "Repost to WhatsApp") {
                        MochiBarGroupItem(onClick = onRepost) { MochiLucideIcon("message-circle") }
                    }
                    MochiTooltip(text = "Share") {
                        MochiBarGroupItem(onClick = { shareSheetState.show() }) { MochiLucideIcon("share-2") }
                    }
                    MochiTooltip(text = "Information") {
                        MochiBarGroupItem(onClick = onInfo) { MochiLucideIcon("info") }
                    }
                }
            }
        }

        MochiShareSheet(
            state = shareSheetState,
            preview = MochiSharePreview(
                title = media.name,
                subtitle = formatBytes(media.size) + " · " + media.mimeType,
                thumbnail = {
                    StatusThumbnail(
                        media = media,
                        modifier = Modifier.size(48.dp).clip(MochiRoundedRectangle(12.dp)),
                        contentScale = ContentScale.Crop,
                    )
                },
            ),
            targets = persistentListOf(
                MochiShareTarget(
                    id = "whatsapp",
                    label = "WhatsApp",
                    icon = { MochiLucideIcon("message-circle", tint = MochiTheme.colorScheme.onSurface) },
                    onClick = onRepost,
                ),
                MochiShareTarget(
                    id = "android-share",
                    label = "More apps",
                    icon = { MochiLucideIcon("share-2", tint = MochiTheme.colorScheme.onSurface) },
                    onClick = onShare,
                ),
            ),
            actions = persistentListOf(
                MochiShareAction(
                    id = "save",
                    label = "Save to gallery",
                    pinned = true,
                    icon = { tint -> MochiLucideIcon("download", tint = tint) },
                    onClick = onDownload,
                ),
                MochiShareAction(
                    id = "repost",
                    label = "Repost to WhatsApp",
                    pinned = true,
                    group = 0,
                    icon = { tint -> MochiLucideIcon("message-circle", tint = tint) },
                    onClick = onRepost,
                ),
                MochiShareAction(
                    id = "share",
                    label = "More sharing options",
                    group = 1,
                    icon = { tint -> MochiLucideIcon("share-2", tint = tint) },
                    onClick = onShare,
                ),
                MochiShareAction(
                    id = "info",
                    label = "Media information",
                    group = 1,
                    icon = { tint -> MochiLucideIcon("info", tint = tint) },
                    onClick = onInfo,
                ),
            ),
        )
    }
}

@Composable
private fun StatusThumbnail(
    media: StatusMedia,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (!media.isVideo) {
        AsyncImage(
            model = media.uri,
            contentDescription = media.name,
            modifier = modifier,
            contentScale = contentScale,
        )
        return
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val frame by produceState<Bitmap?>(initialValue = null, key1 = media.uri) {
        value = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, media.uri)
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(
                        500_000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        480,
                        800,
                    )
                } else {
                    retriever.getFrameAtTime(
                        500_000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    )
                }
                bitmap?.let {
                    if (it.width <= 480 && it.height <= 800) {
                        it
                    } else {
                        val scale = minOf(480f / it.width, 800f / it.height).coerceAtMost(1f)
                        Bitmap.createScaledBitmap(
                            it,
                            (it.width * scale).roundToInt().coerceAtLeast(1),
                            (it.height * scale).roundToInt().coerceAtLeast(1),
                            true,
                        )
                    }
                }
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }
    }

    val thumbnail = frame
    if (thumbnail != null) {
        Image(
            bitmap = thumbnail.asImageBitmap(),
            contentDescription = media.name,
            modifier = modifier,
            contentScale = contentScale,
        )
    } else {
        Box(
            modifier = modifier.background(MochiTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            MochiLucideIcon(
                "video",
                tint = MochiTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000 -> "${"%.1f".format(bytes / 1_000_000f)} MB"
    bytes >= 1_000 -> "${"%.1f".format(bytes / 1_000f)} KB"
    else -> "$bytes B"
}


private fun checkStorageAccess(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
    else androidx.core.content.ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_EXTERNAL_STORAGE,
    ) == PackageManager.PERMISSION_GRANTED
