package top.app.market.domain.model.preference

import top.app.market.R
import top.app.market.platform.AppStrings

enum class FDroidMirror(
    val token: String,
    private val displayNameResId: Int,
    val repoBaseUrl: String,
) {
    NJU(
        token = "nju",
        displayNameResId = R.string.fdroid_mirror_nju,
        repoBaseUrl = "https://mirror.nju.edu.cn/fdroid/repo",
    ),
    TUNA(
        token = "tuna",
        displayNameResId = R.string.fdroid_mirror_tuna,
        repoBaseUrl = "https://mirrors.tuna.tsinghua.edu.cn/fdroid/repo",
    ),
    OFFICIAL(
        token = "official",
        displayNameResId = R.string.fdroid_mirror_official,
        repoBaseUrl = "https://f-droid.org/repo",
    );

    val displayName: String get() = AppStrings.get(displayNameResId)

    companion object {
        val Default: FDroidMirror = NJU

        fun fromToken(token: String?): FDroidMirror =
            entries.firstOrNull { it.token.equals(token, ignoreCase = true) } ?: Default
    }
}
