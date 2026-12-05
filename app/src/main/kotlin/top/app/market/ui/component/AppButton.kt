package top.app.market.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.app.market.R
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.ui.model.AppActionKind
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButtonColors
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

// App-wide replacement for miuix Button/TextButton: same API surface, but labels render at
// body2 (14.sp) instead of the stock 17.sp button style, shrinking down to 8.sp before
// ellipsizing when the button is narrower than its text.
private val AppButtonMinFontSize = 8.sp

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = ButtonDefaults.CornerRadius,
    minWidth: Dp = ButtonDefaults.MinWidth,
    minHeight: Dp = ButtonDefaults.MinHeight,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    insideMargin: PaddingValues = ButtonDefaults.InsideMargin,
) {
    AppButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = cornerRadius,
        minWidth = minWidth,
        minHeight = minHeight,
        colors = colors,
        insideMargin = insideMargin,
    ) {
        AppButtonText(text)
    }
}

@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = ButtonDefaults.CornerRadius,
    minWidth: Dp = ButtonDefaults.MinWidth,
    minHeight: Dp = ButtonDefaults.MinHeight,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    insideMargin: PaddingValues = ButtonDefaults.InsideMargin,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = cornerRadius,
        minWidth = minWidth,
        minHeight = minHeight,
        colors = colors,
        insideMargin = insideMargin,
        content = content,
    )
}

@Composable
fun AppTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = ButtonDefaults.CornerRadius,
    minWidth: Dp = ButtonDefaults.MinWidth,
    minHeight: Dp = ButtonDefaults.MinHeight,
    colors: TextButtonColors = ButtonDefaults.textButtonColors(),
    insideMargin: PaddingValues = ButtonDefaults.InsideMargin,
) {
    val mappedColors = remember(colors) {
        ButtonColors(
            color = colors.color,
            disabledColor = colors.disabledColor,
            contentColor = colors.textColor,
            disabledContentColor = colors.disabledTextColor,
        )
    }
    AppButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = cornerRadius,
        minWidth = minWidth,
        minHeight = minHeight,
        colors = mappedColors,
        insideMargin = insideMargin,
    ) {
        AppButtonText(text)
    }
}

/** Standalone button label for custom [AppButton] content; color defaults to the button's content color. */
@Composable
fun AppButtonText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
) {
    val style = MiuixTheme.textStyles.body2
    val maxFontSize = style.fontSize.takeUnless { it == TextUnit.Unspecified } ?: 14.sp
    val minFontSize = if (maxFontSize.value < AppButtonMinFontSize.value) maxFontSize else AppButtonMinFontSize
    Text(
        text = text,
        modifier = modifier,
        color = color ?: Color.Unspecified,
        autoSize = DescendingSpAutoSize(minFontSize = minFontSize, maxFontSize = maxFontSize),
        style = style,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

private data class DescendingSpAutoSize(
    val minFontSize: TextUnit,
    val maxFontSize: TextUnit,
) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(
        constraints: Constraints,
        text: AnnotatedString,
    ): TextUnit {
        var currentSp = maxFontSize.value
        while (currentSp > minFontSize.value) {
            val result = performLayout(constraints, text, currentSp.sp)
            val overflowed = result.hasVisualOverflow ||
                    (result.lineCount > 0 && result.isLineEllipsized(0))
            if (!overflowed) return currentSp.sp
            currentSp -= 0.5f
        }
        return minFontSize
    }
}

// Compact action-button metrics, matching the payload_extract_gui look.
private val ActionButtonMinHeight = 32.dp
private val ActionButtonInsideMargin = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
private val ActiveDownloadPhases = setOf(
    DownloadPhase.QUEUED,
    DownloadPhase.DOWNLOADING,
    DownloadPhase.PAUSED,
    DownloadPhase.INSTALLING,
    DownloadPhase.AWAITING_USER_ACTION,
)
private val CancelableDownloadPhases = setOf(
    DownloadPhase.QUEUED,
    DownloadPhase.DOWNLOADING,
    DownloadPhase.AWAITING_USER_ACTION,
)

/** 线框按钮配色：透明/极淡底 + 主色描边与文字，用于安装/下载类动作按钮。 */
@Composable
fun appOutlinedButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    color = Color.Transparent,
    disabledColor = Color.Transparent,
    contentColor = MiuixTheme.colorScheme.primary,
    disabledContentColor = MiuixTheme.colorScheme.disabledPrimaryButton,
)

/**
 * 给按钮施加线框描边。[AppButton] 内部的 squircleSurface 透明时不绘制填充，
 * 因此在该 modifier 中绘制描边即可得到线框外观。
 */
@Composable
fun Modifier.appOutlinedButtonBorder(
    enabled: Boolean,
    cornerRadius: Dp = 100.dp,
    color: Color = MiuixTheme.colorScheme.primary,
): Modifier = this.squircleBorder(
    width = 1.dp,
    color = if (enabled) color else MiuixTheme.colorScheme.disabledOnSurface,
    cornerRadius = cornerRadius,
)

@Composable
fun AppCompactButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = appOutlinedButtonColors(),
    minHeight: Dp = ActionButtonMinHeight,
    insideMargin: PaddingValues = ActionButtonInsideMargin,
    cornerRadius: Dp = 100.dp,
    filled: Boolean = false,
    borderColor: Color = MiuixTheme.colorScheme.primary,
) {
    AppButton(
        text = text,
        onClick = onClick,
        enabled = enabled,
        colors = if (filled) ButtonDefaults.buttonColorsPrimary() else colors,
        cornerRadius = cornerRadius,
        minHeight = minHeight,
        insideMargin = insideMargin,
        modifier = if (filled) {
            modifier
        } else {
            modifier.appOutlinedButtonBorder(enabled, cornerRadius, borderColor)
        },
    )
}

@Composable
private fun tintedContainerColor(): Color =
    MiuixTheme.colorScheme.primary.copy(alpha = if (isSystemInDarkTheme()) 0.2f else 0.08f)

/** 不透明的淡色底：用于 squircleSurface，避免半透明底让进度填充透出底层内容。 */
@Composable
private fun opaqueTintedContainerColor(): Color =
    tintedContainerColor().compositeOver(MiuixTheme.colorScheme.surface)

@Composable
fun AppActionButton(
    packageName: String,
    actionText: String,
    actionKind: AppActionKind,
    downloadState: DownloadState?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = ActionButtonMinHeight,
    insideMargin: PaddingValues = ActionButtonInsideMargin,
    cornerRadius: Dp = 100.dp,
    filled: Boolean = false,
    onAction: () -> Unit,
    onResumeDownload: () -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onCancel: (String) -> Unit,
) {
    // 无账号体系可执行预约,按钮仅作状态展示。
    if (actionKind == AppActionKind.RESERVE) {
        AppCompactButton(
            text = actionText,
            onClick = {},
            enabled = false,
            modifier = modifier,
            minHeight = minHeight,
            insideMargin = insideMargin,
            cornerRadius = cornerRadius,
            filled = filled,
        )
        return
    }

    val activePhase = downloadState?.phase in ActiveDownloadPhases
    // Active transfer or install: the button itself becomes the progress indicator.
    if (downloadState != null && activePhase) {
        val percent = downloadState.progress
        DownloadProgressButton(
            label = when (downloadState.phase) {
                DownloadPhase.PAUSED -> stringResource(R.string.download_paused)
                DownloadPhase.INSTALLING -> stringResource(R.string.installing_short)
                DownloadPhase.AWAITING_USER_ACTION -> stringResource(R.string.waiting_install_confirmation)
                else -> percent?.let { "$it%" } ?: stringResource(R.string.downloading_short)
            },
            fraction = (percent ?: 0).coerceIn(0, 100) / 100f,
            onClick = {
                if (downloadState.isPaused) {
                    onResumeDownload()
                } else if (downloadState.phase in CancelableDownloadPhases) {
                    onCancel(packageName)
                }
            },
            modifier = modifier,
            minHeight = minHeight,
            insideMargin = insideMargin,
            cornerRadius = cornerRadius,
        )
        return
    }

    val buttonText = when {
        // Downloaded and waiting for the user to install it.
        downloadState?.isComplete == true -> stringResource(R.string.install)
        else -> actionText
    }
    val click: () -> Unit =
        if (downloadState?.isComplete == true) ({ onInstallDownloaded(packageName) }) else onAction
    // 安装/更新等动作按钮统一线框样式；"打开"保持中性线框。
    val neutral = downloadState == null && actionKind == AppActionKind.OPEN
    AppCompactButton(
        text = buttonText,
        onClick = click,
        enabled = enabled,
        modifier = modifier,
        colors = if (neutral) {
            ButtonDefaults.buttonColors(
                color = Color.Transparent,
                contentColor = MiuixTheme.colorScheme.onSurface,
            )
        } else {
            appOutlinedButtonColors()
        },
        borderColor = if (neutral) MiuixTheme.colorScheme.outline else MiuixTheme.colorScheme.primary,
        minHeight = minHeight,
        insideMargin = insideMargin,
        cornerRadius = cornerRadius,
        filled = filled,
    )
}

/**
 * Download button whose solid-primary fill grows left -> right with [fraction] over a translucent
 * base. The percentage label is rendered twice — once in the base-contrast color, once in the
 * fill-contrast color clipped to the filled region — so the text auto-splits between black/white
 * at the moving fill boundary. The fast-changing [fraction] is read only inside draw blocks.
 */
@Composable
private fun DownloadProgressButton(
    label: String,
    fraction: Float,
    modifier: Modifier = Modifier,
    minHeight: Dp = ActionButtonMinHeight,
    insideMargin: PaddingValues = ActionButtonInsideMargin,
    cornerRadius: Dp = 100.dp,
    onClick: () -> Unit,
) {
    val primary = MiuixTheme.colorScheme.primary
    val base = opaqueTintedContainerColor()
    val baseTextColor = contrastColor(
        foreground = primary,
        background = base.compositeOver(MiuixTheme.colorScheme.surface),
    )
    val fillTextColor = contrastColor(
        foreground = MiuixTheme.colorScheme.onPrimary,
        background = primary,
    )
    val animatedFraction = animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 300),
        label = "downloadFill",
    )
    Box(
        modifier = modifier
            .widthIn(min = ButtonDefaults.MinWidth)
            .heightIn(min = minHeight)
            .squircleSurface(color = base, cornerRadius = cornerRadius)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // Solid fill (draw phase reads the animated fraction).
        Box(
            Modifier.matchParentSize().drawBehind {
                val filledWidth = size.width * animatedFraction.value
                if (filledWidth > 0f) drawRect(
                    color = primary,
                    size = Size(filledWidth, size.height)
                )
            },
        )
        // Base label — visible over the translucent (unfilled) area. Size-defining child.
        AppButtonText(
            text = label,
            color = baseTextColor,
            modifier = Modifier.padding(insideMargin),
        )
        // Same label in the fill-contrast color, clipped to the filled region so it covers the
        // base label only where the fill has reached.
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithContent {
                    clipRect(right = size.width * animatedFraction.value) {
                        this@drawWithContent.drawContent()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            AppButtonText(
                text = label,
                color = fillTextColor,
                modifier = Modifier.padding(insideMargin),
            )
        }
    }
}

/**
 * 占据整行的批量更新按钮。视觉与 [AppActionButton] 的更新态一致：
 * 空闲为线框 + 主色文字，下载中/暂停为 tinted 底 + 主色进度填充 + 双层对比文字；
 * 仅文字标签和尺寸不同。
 */
@Composable
fun UpdateAllProgressButton(
    label: String,
    fraction: Float,
    downloading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = ActionButtonMinHeight,
    cornerRadius: Dp = 100.dp,
) {
    val primary = MiuixTheme.colorScheme.primary
    val base = opaqueTintedContainerColor()
    // 与 AppActionButton 相同的文字取色：下载态用对比色，空闲态用主色。
    val baseTextColor = if (downloading) {
        contrastColor(
            foreground = primary,
            background = base.compositeOver(MiuixTheme.colorScheme.surface),
        )
    } else {
        primary
    }
    val fillTextColor = contrastColor(
        foreground = MiuixTheme.colorScheme.onPrimary,
        background = primary,
    )
    val animatedFraction = animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 300),
        label = "updateAllFill",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .then(
                if (downloading) {
                    Modifier.squircleSurface(color = base, cornerRadius = cornerRadius)
                } else {
                    Modifier.squircleBorder(width = 1.dp, color = primary, cornerRadius = cornerRadius)
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // 主色进度填充，裁剪成 squircle 圆角（与 DownloadProgressButton 一致）。
        Box(
            Modifier
                .matchParentSize()
                .squircleClip(cornerRadius)
                .drawBehind {
                    val filledWidth = size.width * animatedFraction.value
                    if (filledWidth > 0f) drawRect(color = primary, size = Size(filledWidth, size.height))
                },
        )
        // 未填充区域文本。
        AppButtonText(
            text = label,
            color = baseTextColor,
            modifier = Modifier.padding(PaddingValues(horizontal = 16.dp, vertical = 6.dp)),
        )
        // 填充区域文本，裁剪到填充宽度内覆盖（仅下载态需要）。
        if (downloading) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        clipRect(right = size.width * animatedFraction.value) {
                            this@drawWithContent.drawContent()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                AppButtonText(
                    text = label,
                    color = fillTextColor,
                    modifier = Modifier.padding(PaddingValues(horizontal = 16.dp, vertical = 6.dp)),
                )
            }
        }
    }
}

internal fun contrastRatio(c1: Color, c2: Color): Float {
    val l1 = c1.luminance()
    val l2 = c2.luminance()
    val max = maxOf(l1, l2)
    val min = minOf(l1, l2)
    return (max + 0.05f) / (min + 0.05f)
}

internal fun contrastColor(foreground: Color, background: Color): Color {
    if (contrastRatio(foreground, background) >= 3.0f) {
        return foreground
    }
    return if (background.luminance() > 0.5f) Color.Black else Color.White
}
