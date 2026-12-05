package top.app.market.ui.util

import android.annotation.SuppressLint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

object LocalAppLocale {
    private val defaultLocale: Locale by lazy { Locale.getDefault() }

    val current: String
        @Composable get() = LocalConfiguration.current.locales[0].toLanguageTag()

    @SuppressLint("LocalContextResourcesRead", "DynamicLocale")
    @Composable
    infix fun provides(value: String?): ProvidedValue<*> {
        val configuration = LocalConfiguration.current
        val context = LocalContext.current

        val targetLocale = when {
            value.isNullOrBlank() -> defaultLocale
            else -> Locale.forLanguageTag(value)
        }

        Locale.setDefault(targetLocale)
        configuration.setLocale(targetLocale)
        val resources = context.resources
        @Suppress("DEPRECATION")
        resources.updateConfiguration(configuration, resources.displayMetrics)

        return LocalConfiguration.provides(configuration)
    }
}
