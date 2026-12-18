package top.app.market.ui.util

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

internal fun Modifier.animatedRect(rect: () -> Rect): Modifier = layout { measurable, _ ->
    val target = rect()
    val width = target.width.roundToInt().coerceAtLeast(0)
    val height = target.height.roundToInt().coerceAtLeast(0)
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(width, height) {
        placeable.place(target.left.roundToInt(), target.top.roundToInt())
    }
}
