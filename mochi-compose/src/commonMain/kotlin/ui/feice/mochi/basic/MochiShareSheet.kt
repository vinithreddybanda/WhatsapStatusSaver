// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.basic.parts.MochiGlyphs
import ui.feice.mochi.effect.elastic.mochiPressDeform
import ui.feice.mochi.effect.glass.LocalMochiGlassShadow
import ui.feice.mochi.effect.glass.MochiNoGlassShadow
import ui.feice.mochi.effect.mask.mochiScrollFadeMask
import ui.feice.mochi.effect.overscroll.mochiContainedScroll
import ui.feice.mochi.effect.overscroll.rememberMochiOverscrollEffect
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListLeadingStyle
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.list.MochiListSectionFooter
import ui.feice.mochi.list.MochiListSectionHeader
import ui.feice.mochi.list.mochiReorderable
import ui.feice.mochi.list.rememberMochiReorderState
import ui.feice.mochi.navigation.MochiBackButton
import ui.feice.mochi.navigation.MochiNavDefaults
import ui.feice.mochi.navigation.MochiNavHost
import ui.feice.mochi.navigation.rememberMochiNavigator
import ui.feice.mochi.shape.MochiCapsule
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.theme.LocalMochiSheetGlass
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.emphasized

private const val ShareRouteMain = "main"
private const val ShareRouteEdit = "edit"
private const val ShareTrailingNavId = "share.trailing"
private val ShareFloatInset = 8.dp
private val ShareTopCornerMax = 48.dp

/**
 * iOS 26 风格的系统级内容分享与动作扩展面板（对齐 `UIActivityViewController`），基于 [MochiSheet]、面板内 [MochiNavHost]、
 * [MochiListSection] 与 [rememberMochiReorderState] 构建。
 *
 * - **双档停靠与材质**：默认停靠在 [MochiSheetDetent.Medium] 半屏悬浮档位（支持液态玻璃折射）并可上拉至 [MochiSheetDetent.Large] 全屏档位；
 * - **同心预览头部**：展示 `48.dp` 连续圆角缩略图、主副标题、可选格式设置入口及与面板顶部圆角同心对齐的关闭按钮；
 * - **双层横向快捷条带**：分别承载近期联系人（`56.dp` 圆形头像 + 右下角渠道角标）与应用目标（`54.dp` 连续圆角方块），具备边缘渐隐遮罩与独立越界回弹；
 * - **分组操作与编辑子页**：置顶项归入顶部收藏卡片，其余操作按 [MochiShareAction.group] 自动分卡；提供 [onActionsOrderChange] 时，
 *   底部显示 [editActionsLabel] 按钮，点击侧推进入「编辑操作」子页增删个人收藏或长按拖拽排序，系统返回键优先退回分享主页而不直接关闭面板。
 *
 * @param state 面板状态控制器，由 [rememberMochiSheetState] 创建
 * @param preview 顶部被分享内容预览信息
 * @param modifier 作用于底层 [MochiSheet] 面板表面的修饰符
 * @param contacts 首排近期联系人列表；为空时不渲染联系人条带
 * @param targets 第二排应用分享目标列表；为空时不渲染目标条带
 * @param actions 下方菜单操作项列表
 * @param editActionsLabel 底部进入编辑子页的按钮文案
 * @param onActionsOrderChange 用户在「编辑操作」子页增删收藏或调整顺序后的回调；为 `null` 时隐藏编辑入口
 * @param dismissOnSelect 点击联系人、应用目标或操作项后是否自动调用 [MochiSheetState.hide]
 * @param hideNavigationBar 半屏悬浮状态下是否自动隐藏系统底部手势横条
 * @param colors 分享面板颜色配置
 */
@Composable
public fun MochiShareSheet(
    state: MochiSheetState,
    preview: MochiSharePreview,
    modifier: Modifier = Modifier,
    contacts: ImmutableList<MochiShareContact> = persistentListOf(),
    targets: ImmutableList<MochiShareTarget> = persistentListOf(),
    actions: ImmutableList<MochiShareAction> = persistentListOf(),
    editActionsLabel: String = "编辑操作…",
    onActionsOrderChange: ((updatedActions: List<MochiShareAction>) -> Unit)? = null,
    dismissOnSelect: Boolean = true,
    hideNavigationBar: Boolean = true,
    colors: MochiShareSheetColors = MochiShareSheetDefaults.colors(),
) {
    var session by rememberSaveable { mutableIntStateOf(0) }
    var wasComposed by remember { mutableStateOf(state.composed) }
    if (wasComposed && !state.composed) {
        session++
    }
    wasComposed = state.composed

    var liveActions by remember { mutableStateOf(actions) }
    LaunchedEffect(actions) { liveActions = actions }
    val currentOrderCallback by rememberUpdatedState(onActionsOrderChange)
    val nav = key(session) { rememberMochiNavigator(ShareRouteMain) }

    MochiSheet(
        state = state,
        modifier = modifier,
        color = colors.sheetBackground,
        hideNavigationBar = hideNavigationBar,
        navigator = nav,
    ) {
        val pageBackground = if (LocalMochiSheetGlass.current) Color.Transparent else colors.sheetBackground
        MochiNavHost(
            navigator = nav,
            spec = MochiNavDefaults.spec(pushBackdrop = pageBackground),
        ) { route ->
            if (route == ShareRouteEdit) {
                ShareEditRoute(
                    actions = liveActions,
                    pageBackground = pageBackground,
                    colors = colors,
                    onBack = { nav.pop() },
                    onActionsChange = { updated ->
                        liveActions = updated.toImmutableList()
                        currentOrderCallback?.invoke(updated)
                    },
                )
            } else {
                ShareMainRoute(
                    state = state,
                    preview = preview,
                    contacts = contacts,
                    targets = targets,
                    actions = liveActions,
                    editActionsLabel = editActionsLabel,
                    showEditButton = onActionsOrderChange != null,
                    dismissOnSelect = dismissOnSelect,
                    pageBackground = pageBackground,
                    colors = colors,
                    onOpenEdit = { nav.push(ShareRouteEdit) },
                )
            }
        }
    }
}

@Composable
private fun ShareMainRoute(
    state: MochiSheetState,
    preview: MochiSharePreview,
    contacts: ImmutableList<MochiShareContact>,
    targets: ImmutableList<MochiShareTarget>,
    actions: ImmutableList<MochiShareAction>,
    editActionsLabel: String,
    showEditButton: Boolean,
    dismissOnSelect: Boolean,
    pageBackground: Color,
    colors: MochiShareSheetColors,
    onOpenEdit: () -> Unit,
) {
    val pinnedActions = remember(actions) { actions.filter { it.pinned }.toImmutableList() }
    val unpinnedGroups = remember(actions) {
        actions.filter { !it.pinned }.groupBy { it.group }.values.map { it.toImmutableList() }.toImmutableList()
    }
    val listColors = MochiListDefaults.colors(
        content = colors.title,
        secondary = colors.subtitle,
        accent = colors.accent,
        destructive = colors.destructive,
    )

    MochiSheetScaffold(
        modifier = Modifier.fillMaxSize().background(pageBackground),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        header = { SharePreviewHeader(state = state, preview = preview, colors = colors) },
    ) {
        if (contacts.isNotEmpty()) {
            ShareContactsStrip(contacts = contacts, colors = colors) { contact ->
                contact.onClick()
                if (dismissOnSelect) state.hide()
            }
        }
        if (contacts.isNotEmpty() && targets.isNotEmpty()) {
            Spacer(Modifier.fillMaxWidth().height(0.5.dp).background(colors.divider))
        }
        if (targets.isNotEmpty()) {
            ShareTargetsStrip(targets = targets, colors = colors) { target ->
                target.onClick()
                if (dismissOnSelect) state.hide()
            }
        }
        if (pinnedActions.isNotEmpty()) {
            MochiListSection(colors = listColors) {
                for (i in pinnedActions.indices) {
                    val action = pinnedActions[i]
                    key(action.id) {
                        ShareActionRow(action = action, colors = colors, listColors = listColors) {
                            action.onClick()
                            if (dismissOnSelect) state.hide()
                        }
                    }
                }
            }
        }
        for (g in unpinnedGroups.indices) {
            val groupItems = unpinnedGroups[g]
            MochiListSection(colors = listColors) {
                for (i in groupItems.indices) {
                    val action = groupItems[i]
                    key(action.id) {
                        ShareActionRow(action = action, colors = colors, listColors = listColors) {
                            action.onClick()
                            if (dismissOnSelect) state.hide()
                        }
                    }
                }
            }
        }
        if (showEditButton) {
            Box(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp), contentAlignment = Alignment.CenterStart) {
                MochiButton(onClick = onOpenEdit, style = MochiButtonStyle.Tonal) {
                    Text(editActionsLabel)
                }
            }
        }
    }
}

@Composable
private fun SharePreviewHeader(state: MochiSheetState, preview: MochiSharePreview, colors: MochiShareSheetColors) {
    val corner = LocalMochiSheetCorner.current
    val thumbShape = remember { MochiRoundedRectangle(MochiShareSheetDefaults.PreviewThumbnailCorner) }
    val titleStyle = MochiTheme.textStyles.body.emphasized()
    val subtitleStyle = MochiTheme.textStyles.footnote
    val optionsStyle = MochiTheme.textStyles.footnote.emphasized()
    val dividerColor = colors.divider.copy(alpha = 0.4f)

    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val gap = if (MochiSheetDetent.Medium in state.detents) {
                    (ShareFloatInset.toPx() * (1f - state.largeness.coerceIn(0f, 1f))).roundToInt().toFloat()
                } else {
                    0f
                }
                val hPx = 0.5.dp.toPx()
                val left = (gap + 16.dp.toPx()).coerceAtMost(size.width * 0.5f)
                val right = (size.width - left).coerceAtLeast(left)
                drawLine(dividerColor, Offset(left, size.height - hPx * 0.5f), Offset(right, size.height - hPx * 0.5f), hPx)
            },
        content = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val thumb = preview.thumbnail
                if (thumb != null) {
                    Box(
                        Modifier
                            .size(MochiShareSheetDefaults.PreviewThumbnailSize)
                            .background(colors.thumbnailContainer, thumbShape)
                            .clip(thumbShape),
                        contentAlignment = Alignment.Center,
                    ) { thumb() }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(preview.title, style = titleStyle, color = colors.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (preview.subtitle != null) {
                        Text(
                            preview.subtitle,
                            style = subtitleStyle,
                            color = colors.subtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (preview.optionsLabel != null) {
                        val optionsClick = preview.onOptionsClick
                        Box(
                            Modifier
                                .padding(top = 2.dp)
                                .then(
                                    if (optionsClick != null) {
                                        Modifier
                                            .mochiPressDeform()
                                            .background(colors.accent.copy(alpha = 0.12f), MochiCapsule)
                                            .clickable(
                                                remember { MutableInteractionSource() },
                                                indication = null,
                                                role = Role.Button,
                                                onClick = optionsClick,
                                            )
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            Text("${preview.optionsLabel} ›", style = optionsStyle, color = colors.accent, maxLines = 1)
                        }
                    }
                }
            }
            Box {
                CompositionLocalProvider(LocalMochiGlassShadow provides MochiNoGlassShadow) {
                    MochiBarIconButton(
                        onClick = { state.hide() },
                        modifier = Modifier.semantics { contentDescription = "关闭分享面板" },
                        navId = ShareTrailingNavId,
                        contentKey = "close",
                    ) { MochiGlyphs.Close(colors.title, size = 14.dp) }
                }
            }
        },
    ) { ms, c ->
        val itemPx = MochiButtonDefaults.BarItemSize.roundToPx()
        val hasFloating = MochiSheetDetent.Medium in state.detents
        val floatGapMax = if (hasFloating) ShareFloatInset.roundToPx() else 0
        val curR = corner?.invoke() ?: 32.dp.toPx()
        val curGap = if (hasFloating) (ShareFloatInset.toPx() * (1f - state.largeness.coerceIn(0f, 1f))).roundToInt() else 0
        val stableR = (curR + curGap).coerceAtMost(ShareTopCornerMax.toPx())
        val lockedTop = (stableR - itemPx / 2f).roundToInt().coerceAtLeast(12.dp.roundToPx())
        val sideGuard = maxOf(lockedTop, floatGapMax + 12.dp.roundToPx())
        val bottomPad = 10.dp.roundToPx()

        val loose = c.copy(minWidth = 0, minHeight = 0)
        val closeBtn = ms[1].measure(loose)
        val infoMaxW = (c.maxWidth - sideGuard * 2 - closeBtn.width - 12.dp.roundToPx()).coerceAtLeast(0)
        val info = ms[0].measure(loose.copy(minWidth = infoMaxW, maxWidth = infoMaxW))
        val rowH = maxOf(itemPx, info.height, closeBtn.height)

        layout(c.maxWidth, lockedTop + rowH + bottomPad) {
            val gap = if (hasFloating) (ShareFloatInset.toPx() * (1f - state.largeness.coerceIn(0f, 1f))).roundToInt() else 0
            val r = corner?.invoke() ?: 32.dp.toPx()
            val curInset = (r - itemPx / 2f).roundToInt().coerceAtLeast(12.dp.roundToPx())
            val sideX = gap + curInset
            val topY = curInset.coerceAtMost(lockedTop)
            info.placeRelative(sideX, topY + (rowH - info.height) / 2)
            closeBtn.placeRelative(c.maxWidth - sideX - closeBtn.width, topY)
        }
    }
}

@Composable
private fun ShareContactsStrip(
    contacts: ImmutableList<MochiShareContact>,
    colors: MochiShareSheetColors,
    onSelect: (MochiShareContact) -> Unit,
) {
    val rowState = rememberLazyListState()
    val overscroll = rememberMochiOverscrollEffect()
    val nameStyle = MochiTheme.textStyles.bodySmall.copy(textAlign = TextAlign.Center)
    val channelStyle = MochiTheme.textStyles.labelSmall.copy(textAlign = TextAlign.Center)

    LazyRow(
        state = rowState,
        overscrollEffect = overscroll,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .mochiScrollFadeMask(rowState, extent = 16.dp, vertical = false)
            .mochiContainedScroll(overscroll),
    ) {
        items(contacts, key = { it.id }) { contact ->
            Column(
                modifier = Modifier
                    .width(MochiShareSheetDefaults.ContactCellWidth)
                    .mochiPressDeform()
                    .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) { onSelect(contact) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(MochiShareSheetDefaults.ContactAvatarSize)) {
                    Box(Modifier.matchParentSize().clip(CircleShape), contentAlignment = Alignment.Center) { contact.avatar() }
                    val badge = contact.badge
                    if (badge != null) {
                        Box(
                            Modifier
                                .align(Alignment.BottomEnd)
                                .size(MochiShareSheetDefaults.ContactBadgeSize)
                                .background(colors.targetContainer, CircleShape)
                                .padding(1.5.dp)
                                .clip(CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { badge() }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    contact.name,
                    style = nameStyle,
                    color = colors.title,
                    maxLines = if (contact.channelLabel != null) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (contact.channelLabel != null) {
                    Text(
                        contact.channelLabel,
                        style = channelStyle,
                        color = colors.subtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareEditRoute(
    actions: ImmutableList<MochiShareAction>,
    pageBackground: Color,
    colors: MochiShareSheetColors,
    onBack: () -> Unit,
    onActionsChange: (List<MochiShareAction>) -> Unit,
) {
    val pinned = remember(actions) { actions.filter { it.pinned }.toImmutableList() }
    val unpinned = remember(actions) { actions.filter { !it.pinned }.toImmutableList() }
    val listColors = MochiListDefaults.colors(
        content = colors.title,
        secondary = colors.subtitle,
        accent = colors.accent,
        destructive = colors.destructive,
    )
    val currentPinned by rememberUpdatedState(pinned)
    val currentUnpinned by rememberUpdatedState(unpinned)
    val currentOnUpdated by rememberUpdatedState(onActionsChange)

    val reorderState = rememberMochiReorderState { from, to ->
        val mutable = currentPinned.toMutableList()
        if (from in mutable.indices && to in mutable.indices && from != to) {
            val moved = mutable.removeAt(from)
            mutable.add(to, moved)
            currentOnUpdated(mutable + currentUnpinned)
        }
    }

    MochiSheetScaffold(
        modifier = Modifier.fillMaxSize().background(pageBackground),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        header = {
            MochiSheetHeader(
                title = "编辑操作",
                navigationIcon = { MochiBackButton(onClick = onBack) },
                actions = { MochiBarButton("完成", onClick = onBack, navId = ShareTrailingNavId) },
            )
        },
    ) {
        Column(Modifier.fillMaxWidth()) {
            MochiListSectionHeader("个人收藏", color = listColors.secondary)
            MochiListCard(colors = listColors, showDividers = !reorderState.isDragging) {
                if (pinned.isEmpty()) {
                    MochiListRow(title = "暂无收藏操作", enabled = false, colors = listColors)
                } else {
                    for (index in pinned.indices) {
                        val action = pinned[index]
                        key(action.id) {
                            MochiListRow(
                                title = action.label,
                                subtitle = action.subtitle,
                                destructive = action.destructive,
                                colors = listColors,
                                leadingStyle = MochiListLeadingStyle.Tile,
                                modifier = Modifier.mochiReorderable(reorderState, action.id, index, listColors.container),
                                leading = {
                                    ShareEditCircleGlyph(
                                        plus = false,
                                        containerColor = colors.destructive,
                                        iconColor = MochiTheme.colorScheme.onError,
                                        description = "移除 ${action.label}",
                                        onClick = {
                                            val nextPinned = currentPinned.filter { it.id != action.id }
                                            val nextUnpinned = currentUnpinned + action.copy(pinned = false)
                                            currentOnUpdated(nextPinned + nextUnpinned)
                                        },
                                    )
                                },
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        action.icon?.let { slot ->
                                            val tint = if (action.destructive) colors.destructive else colors.subtitle
                                            Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { slot(tint) }
                                        }
                                        ShareDragHandleGlyph(colors.subtitle.copy(alpha = 0.6f))
                                    }
                                },
                            )
                        }
                    }
                }
            }
            if (pinned.size > 1) {
                MochiListSectionFooter("长按操作行并上下拖动可调整显示顺序。", color = listColors.secondary)
            }
        }

        if (unpinned.isNotEmpty()) {
            MochiListSection(header = "其他操作", colors = listColors) {
                for (i in unpinned.indices) {
                    val action = unpinned[i]
                    key(action.id) {
                        MochiListRow(
                            title = action.label,
                            subtitle = action.subtitle,
                            destructive = action.destructive,
                            colors = listColors,
                            leadingStyle = MochiListLeadingStyle.Tile,
                            leading = {
                                ShareEditCircleGlyph(
                                    plus = true,
                                    containerColor = colors.accent,
                                    iconColor = MochiTheme.colorScheme.onPrimary,
                                    description = "添加 ${action.label}",
                                    onClick = {
                                        val nextPinned = currentPinned + action.copy(pinned = true)
                                        val nextUnpinned = currentUnpinned.filter { it.id != action.id }
                                        currentOnUpdated(nextPinned + nextUnpinned)
                                    },
                                )
                            },
                            trailing = action.icon?.let { slot ->
                                {
                                    val tint = if (action.destructive) colors.destructive else colors.title
                                    Box(Modifier.size(MochiShareSheetDefaults.ActionIconSize), contentAlignment = Alignment.Center) {
                                        slot(tint)
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
