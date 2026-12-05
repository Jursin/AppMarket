package top.app.market.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.koin.compose.koinInject
import top.app.market.R
import top.app.market.platform.UiPlatform

/** 平台不支持直接安装（桌面端）时，「安装」动作实际是保存安装包，文案改用「下载」。 */
@Composable
fun installActionText(): String {
    val uiPlatform = koinInject<UiPlatform>()
    return stringResource(
        if (uiPlatform.packageInstallationSupported) R.string.install else R.string.download,
    )
}
