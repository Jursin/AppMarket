package top.app.market.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.app.market.R
import top.app.market.domain.model.market.AppComment
import top.app.market.ui.component.AppAsyncImage
import top.app.market.ui.util.formatCount
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.LikeSelected
import top.yukonga.miuix.kmp.icon.symbol.Unstar
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

@Composable
internal fun CommentContent(comment: AppComment) {
    val body = remember(comment.content) {
        comment.content.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        CommentAvatar(comment)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CommentHeader(comment)
            Text(
                text = body,
                color = MiuixTheme.colorScheme.onSurface,
                style = MiuixTheme.textStyles.paragraph.copy(lineHeight = 22.sp),
            )
        }
    }
}

@Composable
private fun CommentAvatar(comment: AppComment) {
    val avatarModifier = Modifier
        .size(36.dp)
        .clip(CircleShape)
    if (comment.avatar.isNotBlank()) {
        AppAsyncImage(
            url = comment.avatar,
            contentDescription = null,
            modifier = avatarModifier.background(MiuixTheme.colorScheme.onSurface.copy(0.08f)),
        )
    } else {
        Box(
            modifier = avatarModifier.background(MiuixTheme.colorScheme.primary.copy(0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = comment.userName.trim().take(1).uppercase().ifBlank { "?" },
                color = MiuixTheme.colorScheme.primary,
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
internal fun CommentHeader(comment: AppComment) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = comment.userName,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.headline1.copy(lineHeight = 22.sp),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (comment.score > 0) {
                Row {
                    // 无 key 的 remember 在 item 位置复用时会保留上一条评论的评分
                    val filled = remember(comment.score) { comment.score.roundToInt().coerceIn(1, 5) }
                    val star = rememberSymbolPainter(MiuixIcons.Symbol.Unstar)
                    repeat(5) { index ->
                        Icon(
                            painter = star,
                            contentDescription = null,
                            tint = if (index < filled) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.onSurface.copy(0.2f)
                            },
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (comment.date.isNotBlank()) {
                Text(
                    text = comment.date,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.footnote2,
                    maxLines = 1,
                )
            }
            if (comment.versionName.isNotBlank()) {
                Text(
                    text = stringResource(R.string.comment_version, comment.versionName),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.footnote2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.weight(1f))
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val likeIcon = rememberSymbolPainter(MiuixIcons.Symbol.LikeSelected)
                Icon(
                    painter = likeIcon,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = if (comment.likeCount > 0L) formatCount(comment.likeCount) else "0",
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.footnote2,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun InfoLine(
    label: String,
    value: String,
    valueColor: Color = MiuixTheme.colorScheme.onSurface,
    onValueClick: (() -> Unit)? = null,
) {
    if (value.isBlank()) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.headline1.copy(lineHeight = 22.sp),
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (onValueClick != null) {
                        Modifier.clickable(
                            onClick = onValueClick,
                            indication = null,
                            interactionSource = null,
                        )
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.TopEnd,
        ) {
            Text(
                text = value,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                color = valueColor,
                style = MiuixTheme.textStyles.body2.copy(lineHeight = 18.sp),
                textAlign = TextAlign.End,
                maxLines = 1,
            )
        }
    }
}

internal fun formatRating(score: Double): String =
    ((score * 10).roundToInt() / 10.0).toString()

internal fun formatAgeClassification(value: String): String {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return ""
    if (trimmed.endsWith("+")) return trimmed
    val digits = trimmed.filter { it.isDigit() }
    return if (digits.isEmpty()) trimmed else "$digits+"
}
