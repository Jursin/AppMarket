package top.app.market.ui.component.blur

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import top.app.market.ui.theme.LocalEnableBlur
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun rememberBlurEnabled(): State<Boolean> {
    val enabled = LocalEnableBlur.current
    return remember(enabled) { mutableStateOf(enabled && isRuntimeShaderSupported()) }
}

@Composable
fun rememberBlurBackdrop(forceGradient: Boolean = false): LayerBackdrop? {
    val blurEnabled = rememberBlurEnabled().value
    if ((!forceGradient && !blurEnabled) || !isRuntimeShaderSupported()) return null
    return rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
}
