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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import ui.feice.mochi.effect.elastic.mochiPressDeform
import ui.feice.mochi.effect.mask.mochiScrollFadeMask
import ui.feice.mochi.effect.overscroll.mochiContainedScroll
import ui.feice.mochi.effect.overscroll.rememberMochiOverscrollEffect
import ui.feice.mochi.list.MochiListColors
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

/**
 * 分享面板顶部的被分享内容预览元数据（对齐 iOS 26 `UIActivityViewController` 头部信息栏）。
 *
 * @param title 被分享对象的主标题（单行加粗展示，超长尾部省略）
 * @param subtitle 次要说明（如文件大小、页数或域名，单行脚注字号）
 * @param optionsLabel 可选的格式或分享选项按钮文案（如「选项」），非空时渲染在副标题下方
 * @param onOptionsClick 点击选项按钮时的回调
 * @param thumbnail 左侧 `48.dp` G2 圆角缩略图插槽；为空时不展示缩略图占位
 */
@Immutable
public class MochiSharePreview(
    public val title: String,
    public val subtitle: String? = null,
    public val optionsLabel: String? = null,
    public val onOptionsClick: (() -> Unit)? = null,
    public val thumbnail: (@Composable () -> Unit)? = null,
)

/**
 * 分享面板首排近期联系人快捷投送项。
 *
 * @param id 稳定唯一标识（用于列表键与状态复用）
 * @param name 联系人或群组名称（居中最多两行展示；存在 [channelLabel] 时单行展示）
 * @param channelLabel 可选的分发渠道说明（如「隔空投送」「信息」）
 * @param avatar `56.dp` 圆形头像内容插槽
 * @param badge 右下角 `20.dp` 渠道角标插槽
 * @param onClick 点击联系人时的回调
 */
@Immutable
public class MochiShareContact(
    public val id: String,
    public val name: String,
    public val channelLabel: String? = null,
    public val avatar: @Composable () -> Unit,
    public val badge: (@Composable () -> Unit)? = null,
    public val onClick: () -> Unit,
)

/**
 * 分享面板第二排应用与系统目标项（如隔空投送、备忘录、邮件等）。
 *
 * @param id 稳定唯一标识
 * @param label 应用或目标名称（居中最多两行展示）
 * @param icon `54.dp` 连续曲率圆角方块图标插槽
 * @param onClick 点击目标时的回调
 */
@Immutable
public class MochiShareTarget(
    public val id: String,
    public val label: String,
    public val icon: @Composable () -> Unit,
    public val onClick: () -> Unit,
)

/**
 * 分享面板下方的分组菜单操作项（如拷贝、存储图像、添加书签等）。
 *
 * @param id 稳定唯一标识（在「编辑操作」中用于固定收藏与拖拽排序身份）
 * @param label 操作主文案
 * @param subtitle 可选补充说明文案
 * @param destructive 是否以警示色渲染（如隐藏或举报类操作）
 * @param pinned 是否置于顶部「个人收藏」分组
 * @param group 未收藏时的所属分组编号；相同编号的操作合并进同一张 `MochiListSection` 卡片
 * @param icon 行尾 `22.dp` 符号图标插槽，回调参数传入当前行解析后的前景色
 * @param onClick 点击操作行时的回调
 */
@Immutable
public class MochiShareAction(
    public val id: String,
    public val label: String,
    public val subtitle: String? = null,
    public val destructive: Boolean = false,
    public val pinned: Boolean = false,
    public val group: Int = 0,
    public val icon: (@Composable (tint: Color) -> Unit)? = null,
    public val onClick: () -> Unit,
) {
    /** 复制当前操作项并按需覆盖指定字段（常用于在「编辑操作」中切换 [pinned] 状态）。 */
    public fun copy(
        id: String = this.id,
        label: String = this.label,
        subtitle: String? = this.subtitle,
        destructive: Boolean = this.destructive,
        pinned: Boolean = this.pinned,
        group: Int = this.group,
        icon: (@Composable (tint: Color) -> Unit)? = this.icon,
        onClick: () -> Unit = this.onClick,
    ): MochiShareAction = MochiShareAction(id, label, subtitle, destructive, pinned, group, icon, onClick)
}

/**
 * [MochiShareSheet] 的颜色配置。
 *
 * @param sheetBackground 面板不透明态底色（开启面板液态玻璃时，半屏档位自动透出底层玻璃，全屏平滑过渡至此颜色）
 * @param title 预览主标题、联系人名称、目标标签及操作行主文案颜色
 * @param subtitle 预览副标题、联系人渠道名及次要说明颜色
 * @param accent 预览选项按钮及编辑态添加收藏图标强调色
 * @param destructive 警示操作文案及编辑态移除收藏按钮颜色
 * @param thumbnailContainer 预览缩略图圆角底块颜色
 * @param targetContainer 应用目标方块与角标托底表面色
 * @param divider 头部与横向条带之间的细分隔线颜色
 */
@Immutable
public data class MochiShareSheetColors(
    public val sheetBackground: Color,
    public val title: Color,
    public val subtitle: Color,
    public val accent: Color,
    public val destructive: Color,
    public val thumbnailContainer: Color,
    public val targetContainer: Color,
    public val divider: Color,
)

/** [MochiShareSheet] 的默认尺寸与主题配色令牌。 */
public object MochiShareSheetDefaults {
    /** 顶部内容预览缩略图边长 */
    public val PreviewThumbnailSize: Dp = 48.dp

    /** 顶部内容预览缩略图连续圆角半径 */
    public val PreviewThumbnailCorner: Dp = 12.dp

    /** 近期联系人单项槽位宽度 */
    public val ContactCellWidth: Dp = 74.dp

    /** 近期联系人圆形头像直径 */
    public val ContactAvatarSize: Dp = 56.dp

    /** 近期联系人右下角渠道角标直径 */
    public val ContactBadgeSize: Dp = 20.dp

    /** 应用分享目标单项槽位宽度 */
    public val TargetCellWidth: Dp = 72.dp

    /** 应用分享目标方块图标边长 */
    public val TargetIconSize: Dp = 54.dp

    /** 应用分享目标连续圆角半径（对齐 iOS 应用图标 `22.37%` 比例） */
    public val TargetIconCorner: Dp = 54.dp * 0.2237f

    /** 操作行尾部符号图标尺寸 */
    public val ActionIconSize: Dp = 22.dp

    /** 解析当前 [MochiTheme] 下的分享面板默认配色。 */
    @Composable
    public fun colors(
        sheetBackground: Color = MochiDefaults.sheetBackground(),
        title: Color = MochiTheme.colorScheme.onSurface,
        subtitle: Color = MochiTheme.colorScheme.onSurfaceVariant,
        accent: Color = MochiTheme.colorScheme.primary,
        destructive: Color = MochiTheme.colorScheme.error,
        thumbnailContainer: Color = MochiDefaults.fill(),
        targetContainer: Color = if (MochiTheme.colorScheme.isDark) {
            MochiTheme.colorScheme.surfaceContainerHigh
        } else {
            MochiTheme.colorScheme.surfaceContainerLowest
        },
        divider: Color = MochiTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    ): MochiShareSheetColors = remember(
        sheetBackground,
        title,
        subtitle,
        accent,
        destructive,
        thumbnailContainer,
        targetContainer,
        divider,
    ) {
        MochiShareSheetColors(
            sheetBackground = sheetBackground,
            title = title,
            subtitle = subtitle,
            accent = accent,
            destructive = destructive,
            thumbnailContainer = thumbnailContainer,
            targetContainer = targetContainer,
            divider = divider,
        )
    }
}

@Composable
internal fun ShareTargetsStrip(
    targets: ImmutableList<MochiShareTarget>,
    colors: MochiShareSheetColors,
    onSelect: (MochiShareTarget) -> Unit,
) {
    val rowState = rememberLazyListState()
    val overscroll = rememberMochiOverscrollEffect()
    val targetShape = remember { MochiRoundedRectangle(MochiShareSheetDefaults.TargetIconCorner) }
    val labelStyle = MochiTheme.textStyles.bodySmall.copy(textAlign = TextAlign.Center)

    LazyRow(
        state = rowState,
        overscrollEffect = overscroll,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .mochiScrollFadeMask(rowState, extent = 16.dp, vertical = false)
            .mochiContainedScroll(overscroll),
    ) {
        items(targets, key = { it.id }) { target ->
            Column(
                modifier = Modifier
                    .width(MochiShareSheetDefaults.TargetCellWidth)
                    .mochiPressDeform()
                    .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) { onSelect(target) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(MochiShareSheetDefaults.TargetIconSize)
                        .background(colors.targetContainer, targetShape)
                        .clip(targetShape),
                    contentAlignment = Alignment.Center,
                ) { target.icon() }
                Spacer(Modifier.height(6.dp))
                Text(
                    target.label,
                    style = labelStyle,
                    color = colors.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun ShareActionRow(action: MochiShareAction, colors: MochiShareSheetColors, listColors: MochiListColors, onSelect: () -> Unit) {
    val iconSlot = action.icon
    MochiListRow(
        title = action.label,
        subtitle = action.subtitle,
        destructive = action.destructive,
        colors = listColors,
        onClick = onSelect,
        trailing = iconSlot?.let { slot ->
            {
                val tint = if (action.destructive) colors.destructive else colors.title
                Box(Modifier.size(MochiShareSheetDefaults.ActionIconSize), contentAlignment = Alignment.Center) { slot(tint) }
            }
        },
    )
}

@Composable
internal fun ShareEditCircleGlyph(plus: Boolean, containerColor: Color, iconColor: Color, description: String, onClick: () -> Unit) {
    val iconColorState = rememberUpdatedState(iconColor)
    Box(
        Modifier
            .size(28.dp)
            .mochiPressDeform()
            .semantics {
                role = Role.Button
                contentDescription = description
            }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            Modifier
                .size(22.dp)
                .background(containerColor, CircleShape)
                .drawWithCache {
                    val stroke = 2.dp.toPx()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val half = size.width * 0.24f
                    onDrawBehind {
                        val c = iconColorState.value
                        drawLine(c, Offset(cx - half, cy), Offset(cx + half, cy), stroke, StrokeCap.Round)
                        if (plus) {
                            drawLine(c, Offset(cx, cy - half), Offset(cx, cy + half), stroke, StrokeCap.Round)
                        }
                    }
                },
        )
    }
}

@Composable
internal fun ShareDragHandleGlyph(color: Color) {
    val colorState = rememberUpdatedState(color)
    Spacer(
        Modifier
            .size(width = 18.dp, height = 14.dp)
            .drawWithCache {
                val stroke = 1.8.dp.toPx()
                val x0 = stroke / 2f
                val x1 = size.width - stroke / 2f
                val yTop = size.height * 0.2f
                val yMid = size.height * 0.5f
                val yBot = size.height * 0.8f
                onDrawBehind {
                    val c = colorState.value
                    drawLine(c, Offset(x0, yTop), Offset(x1, yTop), stroke, StrokeCap.Round)
                    drawLine(c, Offset(x0, yMid), Offset(x1, yMid), stroke, StrokeCap.Round)
                    drawLine(c, Offset(x0, yBot), Offset(x1, yBot), stroke, StrokeCap.Round)
                }
            },
    )
}
