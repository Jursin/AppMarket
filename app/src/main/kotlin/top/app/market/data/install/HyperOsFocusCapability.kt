package top.app.market.data.install

import android.content.Context
import android.provider.Settings

object HyperOsFocusCapability {

    enum class FocusMode { OS2, OS3 }

    fun detectMode(context: Context): FocusMode? {
        val protocol = runCatching {
            Settings.System.getInt(context.contentResolver, "notification_focus_protocol")
        }.getOrDefault(0)
        return when {
            protocol >= 3 -> FocusMode.OS3
            protocol == 2 -> FocusMode.OS2
            else -> null
        }
    }
}
