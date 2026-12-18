package top.app.market.data.platform

import kotlin.concurrent.Volatile

object DebugLogging {
    @Volatile
    var enabled: Boolean = false
}


inline fun debugLog(tag: String, message: () -> String) {
    if (DebugLogging.enabled) writeDebugLog(tag, message())
}
