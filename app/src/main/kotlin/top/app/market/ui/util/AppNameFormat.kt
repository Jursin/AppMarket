package top.app.market.ui.util

import top.app.market.domain.model.market.AppSource

data class AppDisplayName(
    val appName: String,
    val description: String,
)

private val OppoAppDescription = Regex("（([^（）]*)）$")

fun String.splitAppDisplayName(source: AppSource?): AppDisplayName {
    val unchanged = AppDisplayName(this, "")
    return when (source) {
        AppSource.XIAOMI, AppSource.VIVO -> {
            val separator = indexOf('-')
            if (separator <= 0) return unchanged
            val appName = substring(0, separator).trim()
            if (appName.isEmpty()) return unchanged
            AppDisplayName(appName, substring(separator + 1).trim())
        }

        AppSource.OPPO -> {
            val match = OppoAppDescription.find(trimEnd()) ?: return unchanged
            val appName = substring(0, match.range.first).trim()
            if (appName.isEmpty()) return unchanged
            AppDisplayName(appName, match.groupValues[1].trim())
        }

        else -> unchanged
    }
}
