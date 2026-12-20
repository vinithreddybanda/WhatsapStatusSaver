// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.theme.MochiTheme

/**
 * 横向编辑菜单（[MochiEditMenu]）中的单个操作项。
 *
 * 支持纯文字或前置小图标加文字，[destructive] 为 `true` 时使用警示红色渲染文字与图标。
 *
 * @param label 操作名称（建议 2–4 个字，单行展示）
 * @param icon 可选前置图标插槽，参数为已按普通 / 破坏性 / 禁用状态解析后的着色
 * @param destructive 是否为删除、撤回等破坏性操作
 * @param enabled 是否可点按；为 `false` 时降低不透明度且不响应点击
 * @param onClick 点击确认该项时的回调（菜单会自动触发轻触感并请求收起）
 */
@Immutable
public class MochiEditMenuItem(
    public val label: String,
    public val icon: (@Composable (tint: Color) -> Unit)? = null,
    public val destructive: Boolean = false,
    public val enabled: Boolean = true,
    public val onClick: () -> Unit,
)

/**
 * 横向编辑菜单（[MochiEditMenu]）的配色。
 *
 * 当主题开启菜单液态玻璃（`MochiTheme.materials.menuGlass`）且底层存在背景取样源时，
 * 胶囊本体自动按主题玻璃材质绘制并适配玻璃上的文字、分隔线、强调色对比度与顶光镜面滑选胶囊；
 * 纯色模式下按实时像素宽高绘制正圆端头 G2 胶囊、等宽镜面描边与双层柔和浮动投影。
 */
@Immutable
public data class MochiEditMenuColors(
    /** 纯色模式下的胶囊实色底色 */
    val container: Color,
    /** 普通操作项的文字与图标颜色 */
    val content: Color,
    /** 破坏性操作项的文字与图标颜色 */
    val destructive: Color,
    /** 按住或滑过操作项时的内缩同心胶囊高亮底色 */
    val highlight: Color,
    /** 相邻操作项之间的内缩细竖向分隔线颜色 */
    val divider: Color,
    /** 纯色胶囊的双层柔和阴影色 */
    val shadow: Color,
    /** 纯色胶囊边缘镜面光泽细描边基准色 */
    val border: Color = Color.Transparent,
)

/** 横向编辑菜单（[MochiEditMenu]）的默认尺寸与配色令牌 */
public object MochiEditMenuDefaults {
    /** 胶囊最小高度（满足舒适触摸热区，大字号下随文字行高自然增高） */
    public val MinHeight: Dp = 46.dp

    /** 单个操作项的水平内边距 */
    public val ItemHorizontalPadding: Dp = 16.dp

    /** 单个操作项的垂直内边距 */
    public val ItemVerticalPadding: Dp = 11.dp

    /** 操作项前置图标的推荐尺寸 */
    public val IconSize: Dp = 17.dp

    /** 操作项图标与文字之间的间距 */
    public val IconSpacing: Dp = 7.dp

    /** 多页分页时左 / 右翻页箭头按钮的宽度 */
    public val ChevronWidth: Dp = 40.dp

    /** 按住或滑选时内缩同心高亮胶囊与外层胶囊边缘的间距 */
    public val HighlightInset: Dp = 4.dp

    /** 相邻操作项之间细竖向分隔线的上下内缩留白 */
    public val DividerVerticalInset: Dp = 11.dp

    /** 胶囊边缘与锚点矩形之间的垂直间距 */
    public val AnchorGap: Dp = 10.dp

    /** 胶囊距窗口安全区域（含状态栏、导航栏与软键盘）的最小边距 */
    public val ScreenMargin: Dp = 12.dp

    /** 可选指向锚点气泡小尖角的高度 */
    public val ArrowHeight: Dp = 6.5.dp

    /** 可选指向锚点气泡小尖角的底边半宽（底边总宽 13dp） */
    public val ArrowHalfWidth: Dp = 6.5.dp

    /** 气泡小尖角与胶囊边缘衔接处的平滑圆角肩部半径 */
    internal val ArrowShoulderFillet: Dp = 3.dp

    /** 长按元素（[mochiEditMenu] / [MochiEditMenuBox]）呼出菜单时的按压缩放比例 */
    public const val AnchorPressScale: Float = 0.97f

    /** 构建编辑菜单配色，默认读取当前 [MochiTheme.colorScheme] */
    @Composable
    public fun colors(
        container: Color = if (MochiTheme.colorScheme.isDark) {
            MochiTheme.colorScheme.surfaceContainerHigh
        } else {
            MochiTheme.colorScheme.surfaceContainerLowest
        },
        content: Color = MochiTheme.colorScheme.onSurface,
        destructive: Color = MochiTheme.colorScheme.error,
        highlight: Color = MochiTheme.colorScheme.onSurface.copy(alpha = if (MochiTheme.colorScheme.isDark) 0.14f else 0.08f),
        divider: Color = MochiTheme.colorScheme.outlineVariant.copy(alpha = if (MochiTheme.colorScheme.isDark) 0.42f else 0.56f),
        shadow: Color = MochiTheme.colorScheme.shadow,
        border: Color = Color.Transparent,
    ): MochiEditMenuColors = remember(container, content, destructive, highlight, divider, shadow, border) {
        MochiEditMenuColors(
            container = container,
            content = content,
            destructive = destructive,
            highlight = highlight,
            divider = divider,
            shadow = shadow,
            border = border,
        )
    }
}
