package top.app.market.domain.model.installer

enum class InstallerAttributionMode(val key: String) {
    AUTO_BY_SOURCE("auto_by_source"),

    GOOGLE_PLAY("google_play"),

    CUSTOM("custom"),

    NONE("none");

    companion object {
        fun fromKey(key: String?): InstallerAttributionMode = when (key) {
            GOOGLE_PLAY.key -> GOOGLE_PLAY
            CUSTOM.key -> CUSTOM
            NONE.key -> NONE
            else -> AUTO_BY_SOURCE
        }
    }
}
