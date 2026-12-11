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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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
    textStyle: TextStyle = MiuixTheme.textStyles.button,
    autoSize: Boolean = false,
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
        AppButtonText(text, style = textStyle, autoSize = autoSize)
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
    textStyle: TextStyle = MiuixTheme.textStyles.button,
    autoSize: Boolean = false,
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
        AppButtonText(text, style = textStyle, autoSize = autoSize)
    }
}

@Composable
fun AppButtonText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    style: TextStyle = MiuixTheme.textStyles.button,
    autoSize: Boolean = false,
) {
    val autoSizeSpec = if (!autoSize) {
        null
    } else {
        val maxFontSize = style.fontSize.takeUnless { it == TextUnit.Unspecified } ?: 14.sp
        val minFontSize = if (maxFontSize.value < 8f) maxFontSize else 8.sp
        DescendingSpAutoSize(minFontSize, maxFontSize)
    }
    Text(
        text = text,
        modifier = modifier,
        color = color ?: Color.Unspecified,
        autoSize = autoSizeSpec,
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

private val ActionButtonInsideMargin = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
private val ActionButtonMinHeight = 32.dp

@Composable
private fun cardButtonTextStyle(): TextStyle =
    MiuixTheme.textStyles.body2.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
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

@Composable
fun appOutlinedButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    color = Color.Transparent,
    disabledColor = Color.Transparent,
    contentColor = MiuixTheme.colorScheme.primary,
    disabledContentColor = MiuixTheme.colorScheme.disabledPrimaryButton,
)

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
    textStyle: TextStyle = cardButtonTextStyle(),
    autoSize: Boolean = true,
) {
    AppButton(
        text = text,
        onClick = onClick,
        enabled = enabled,
        colors = if (filled) ButtonDefaults.buttonColorsPrimary() else colors,
        cornerRadius = cornerRadius,
        minHeight = minHeight,
        insideMargin = insideMargin,
        textStyle = textStyle,
        autoSize = autoSize,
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
    textStyle: TextStyle = cardButtonTextStyle(),
    autoSize: Boolean = true,
    onAction: () -> Unit,
    onResumeDownload: () -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onCancel: (String) -> Unit,
) {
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
            textStyle = textStyle,
            autoSize = autoSize,
        )
        return
    }

    val activePhase = downloadState?.phase in ActiveDownloadPhases
    if (downloadState != null && activePhase) {
        val percent = downloadState.progress
        DownloadProgressButton(
            label = when (downloadState.phase) {
                DownloadPhase.PAUSED -> stringResource(R.string.resume)
                DownloadPhase.INSTALLING -> stringResource(R.string.btn_installing)
                DownloadPhase.AWAITING_USER_ACTION -> stringResource(R.string.btn_pending)
                DownloadPhase.QUEUED -> stringResource(R.string.btn_connecting)
                else -> percent
                    ?.let { stringResource(R.string.btn_progress, it.toFloat()) }
                    ?: stringResource(R.string.btn_connecting)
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
            textStyle = textStyle,
            autoSize = autoSize,
        )
        return
    }

    val buttonText = when {
        downloadState?.isComplete == true -> stringResource(R.string.install)
        else -> actionText
    }
    val click: () -> Unit =
        if (downloadState?.isComplete == true) ({ onInstallDownloaded(packageName) }) else onAction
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
        textStyle = textStyle,
        autoSize = autoSize,
    )
}

@Composable
fun DownloadProgressButton(
    label: String,
    fraction: Float,
    modifier: Modifier = Modifier,
    minHeight: Dp = ActionButtonMinHeight,
    insideMargin: PaddingValues = ActionButtonInsideMargin,
    cornerRadius: Dp = 100.dp,
    textStyle: TextStyle = cardButtonTextStyle(),
    autoSize: Boolean = true,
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
            .squircleClip(cornerRadius)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.matchParentSize().drawBehind {
                val filledWidth = size.width * animatedFraction.value
                if (filledWidth > 0f) drawRect(
                    color = primary,
                    size = Size(filledWidth, size.height)
                )
            },
        )
        AppButtonText(
            text = label,
            color = baseTextColor,
            modifier = Modifier.padding(insideMargin),
            style = textStyle,
            autoSize = autoSize,
        )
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
                style = textStyle,
                autoSize = autoSize,
            )
        }
        Box(Modifier.matchParentSize().squircleBorder(width = 1.dp, color = primary, cornerRadius = cornerRadius))
    }
}

@Composable
fun UpdateAllProgressButton(
    label: String,
    fraction: Float,
    downloading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = ButtonDefaults.MinHeight,
    cornerRadius: Dp = 100.dp,
) {
    val primary = MiuixTheme.colorScheme.primary
    val base = if (downloading) opaqueTintedContainerColor() else primary
    val baseTextColor = if (downloading) {
        contrastColor(foreground = primary, background = base.compositeOver(MiuixTheme.colorScheme.surface))
    } else {
        contrastColor(foreground = MiuixTheme.colorScheme.onPrimary, background = primary)
    }
    val fillTextColor = contrastColor(foreground = MiuixTheme.colorScheme.onPrimary, background = primary)
    val animatedFraction = animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 300),
        label = "updateAllFill",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .squircleSurface(color = base, cornerRadius = cornerRadius)
            .squircleClip(cornerRadius)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = baseTextColor,
            modifier = Modifier.padding(ActionButtonInsideMargin),
            style = MiuixTheme.textStyles.button,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        if (downloading) {
            Box(
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        val filledWidth = size.width * animatedFraction.value
                        if (filledWidth > 0f) drawRect(color = primary, size = Size(filledWidth, size.height))
                    },
            )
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
                Text(
                    text = label,
                    color = fillTextColor,
                    modifier = Modifier.padding(ActionButtonInsideMargin),
                    style = MiuixTheme.textStyles.button,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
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
