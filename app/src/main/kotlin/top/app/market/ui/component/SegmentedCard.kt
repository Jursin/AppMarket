package top.app.market.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.LocalContentColor

val CardCornerRadius = 20.dp

/** 拆分卡片的一片：首片带上圆角、末片带下圆角、中间纯背景，使连续条目读作一张卡片；用 [squircleSurface] 把涟漪裁进圆角 */
@Composable
fun CardSegmentContainer(
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.defaultColors()
    val topCorner = if (isFirst) CardCornerRadius else 0.dp
    val bottomCorner = if (isLast) CardCornerRadius else 0.dp
    val surfaceModifier = if (topCorner == 0.dp && bottomCorner == 0.dp) {
        Modifier.background(colors.color)
    } else {
        Modifier.squircleSurface(colors.color, topCorner, topCorner, bottomCorner, bottomCorner)
    }
    CompositionLocalProvider(LocalContentColor provides colors.contentColor) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
                .then(surfaceModifier),
            content = content,
        )
    }
}

class CardItem(
    val key: String,
    val content: @Composable ColumnScope.() -> Unit,
)

fun LazyListScope.groupedCardItems(
    keyPrefix: String,
    items: List<CardItem>,
    horizontalPadding: Dp = 12.dp,
    outerTopPadding: Dp = 0.dp,
    outerBottomPadding: Dp = 0.dp,
    contentType: Any? = "card_segment",
) {
    if (items.isEmpty()) return
    val lastIndex = items.lastIndex
    items.forEachIndexed { index, cardItem ->
        item(key = "$keyPrefix:${cardItem.key}", contentType = contentType) {
            CardSegmentContainer(
                isFirst = index == 0,
                isLast = index == lastIndex,
                modifier = Modifier.padding(
                    top = if (index == 0) outerTopPadding else 0.dp,
                    bottom = if (index == lastIndex) outerBottomPadding else 0.dp,
                ),
                horizontalPadding = horizontalPadding,
                content = cardItem.content,
            )
        }
    }
}
