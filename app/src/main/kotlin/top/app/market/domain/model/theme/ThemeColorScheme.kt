package top.app.market.domain.model.theme

enum class ThemeColorMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeColorMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class ThemePaletteStyle(val key: String) {
    TONAL_SPOT("tonal_spot"),
    NEUTRAL("spritz"),
    VIBRANT("vibrant"),
    EXPRESSIVE("expressive"),
    RAINBOW("rainbow"),
    FRUIT_SALAD("fruit_salad"),
    MONOCHROME("monochrome"),
    FIDELITY("fidelity"),
    CONTENT("content");

    companion object {
        fun fromKey(key: String?): ThemePaletteStyle = entries.firstOrNull { it.key == key } ?: TONAL_SPOT
    }
}

/** 强调色种子色，Default 表示跟随系统取色。 */
enum class ThemeAccentColor(val key: String, val seedColor: Long?) {
    DEFAULT("default", null),
    BLUE("blue", 0xFF3482FF),
    PURPLE("purple", 0xFF6750A4),
    PINK("pink", 0xFFB0006D),
    RED("red", 0xFFBA1A1A),
    ORANGE("orange", 0xFFB65D00),
    YELLOW("yellow", 0xFF7D5700),
    GREEN("green", 0xFF006D3B),
    TEAL("teal", 0xFF006A6A);

    companion object {
        fun fromKey(key: String?): ThemeAccentColor = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}
