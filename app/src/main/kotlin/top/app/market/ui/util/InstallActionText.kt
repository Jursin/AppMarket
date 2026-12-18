package top.app.market.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.koin.compose.koinInject
import top.app.market.R
import top.app.market.platform.UiPlatform

@Composable
fun installActionText(): String {
    val uiPlatform = koinInject<UiPlatform>()
    return stringResource(
        if (uiPlatform.packageInstallationSupported) R.string.install else R.string.download,
    )
}
