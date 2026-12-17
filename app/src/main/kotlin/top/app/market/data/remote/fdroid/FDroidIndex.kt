package top.app.market.data.remote.fdroid

import top.app.market.domain.model.preference.FDroidMirror

internal data class FDroidLocalizedText(
    val locale: String,
    val name: String,
    val summary: String,
    val description: String,
    val whatsNew: String,
    val icon: String,
    val screenshots: List<String>,
)

internal data class FDroidIndexVersion(
    val versionName: String,
    val versionCode: Long,
    val apkName: String,
    val apkSize: Long,
    val apkHash: String,
    val signer: String,
    val minSdkVersion: Int,
    val added: Long,
)

internal data class FDroidIndexApp(
    val packageName: String,
    val icon: String,
    val versionName: String,
    val versionCode: Long,
    val apkName: String,
    val apkSize: Long,
    val lastUpdated: Long,
    val zh: FDroidLocalizedText?,
    val en: FDroidLocalizedText?,
    val apkHash: String = "",
    val signer: String = "",
    val versions: List<FDroidIndexVersion> = emptyList(),
) {
    private fun text(pick: (FDroidLocalizedText) -> String): String =
        zh?.let(pick)?.takeIf { it.isNotBlank() } ?: en?.let(pick).orEmpty()

    val displayName: String get() = text { it.name }.ifBlank { packageName }
    val summary: String get() = text { it.summary }
    val description: String get() = text { it.description }
    val whatsNew: String get() = text { it.whatsNew }
    val searchKey: String = listOfNotNull(packageName, zh?.name, zh?.summary, en?.name, en?.summary)
        .joinToString("\n")
        .lowercase()
}

internal class FDroidIndex(val apps: List<FDroidIndexApp>) {
    private val byPackage: Map<String, FDroidIndexApp> = apps.associateBy { it.packageName }

    fun find(packageName: String): FDroidIndexApp? = byPackage[packageName]
}

internal interface FDroidIndexSource {
    suspend fun load(mirror: FDroidMirror): FDroidIndex
}
