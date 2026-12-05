package top.app.market.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key

@Composable
fun AppLocaleProvider(
    localeTag: String?,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalAppLocale provides localeTag,
    ) {
        key(localeTag) {
            content()
        }
    }
}
