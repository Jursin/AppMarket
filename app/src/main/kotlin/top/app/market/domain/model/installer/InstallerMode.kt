package top.app.market.domain.model.installer

enum class InstallerMode(val key: String) {
    STANDARD("standard"),
    SHIZUKU("shizuku"),
    DHIZUKU("dhizuku"),
    ROOT("root"),
    THIRD_PARTY("third_party");

    companion object {
        fun fromKey(key: String?): InstallerMode = when (key) {
            SHIZUKU.key -> SHIZUKU
            DHIZUKU.key -> DHIZUKU
            ROOT.key -> ROOT
            THIRD_PARTY.key, "custom" -> THIRD_PARTY
            else -> STANDARD
        }
    }
}
