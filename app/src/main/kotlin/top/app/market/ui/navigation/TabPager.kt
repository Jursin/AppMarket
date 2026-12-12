package top.app.market.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val TabPagerSpringSpec = spring(
    stiffness = 322.2f,
    dampingRatio = 32.31f / (2f * kotlin.math.sqrt(322.2f)),
    visibilityThreshold = 0.0005f,
)

@Stable
class MainPagerState(
    val pageCount: Int,
    initialPage: Int,
    private val coroutineScope: CoroutineScope,
) {
    private val offset = Animatable(initialPage.toFloat())

    val position: Float get() = offset.value

    var selectedPage by mutableIntStateOf(initialPage)
        private set

    private var navJob: Job? = null

    fun animateToPage(targetIndex: Int) {
        val target = targetIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        if (target == selectedPage) return
        navJob?.cancel()
        selectedPage = target
        navJob = coroutineScope.launch {
            val myJob = coroutineContext.job
            try {
                offset.animateTo(target.toFloat(), TabPagerSpringSpec)
            } finally {
                if (navJob == myJob) {
                    selectedPage = offset.value.roundToInt()
                }
            }
        }
    }
}

@Composable
fun rememberMainPagerState(
    pageCount: Int,
    initialPage: Int = 0,
): MainPagerState {
    val coroutineScope = rememberCoroutineScope()
    val startPage = initialPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
    var savedPage by rememberSaveable { mutableIntStateOf(startPage) }
    val state = remember(pageCount, coroutineScope) {
        MainPagerState(pageCount, savedPage, coroutineScope)
    }
    SideEffect { savedPage = state.selectedPage }
    return state
}

/** 位移与方向都在绘制阶段读，切换方向只重绘不重组。 */
@Composable
internal fun TabPager(
    pageCount: Int,
    position: () -> Float,
    vertical: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (Int) -> Unit,
) {
    val positionState = rememberUpdatedState(position)
    val verticalState = rememberUpdatedState(vertical)
    Layout(
        modifier = modifier.clipToBounds(),
        content = {
            repeat(pageCount) { page ->
                key(page) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val delta = page - positionState.value()
                                if (verticalState.value) {
                                    translationY = delta * size.height
                                } else {
                                    translationX = delta * size.width
                                }
                            },
                    ) { content(page) }
                }
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val placeables = measurables.map { it.measure(Constraints.fixed(width, height)) }
        layout(width, height) {
            placeables.forEach { it.placeRelative(0, 0) }
        }
    }
}
