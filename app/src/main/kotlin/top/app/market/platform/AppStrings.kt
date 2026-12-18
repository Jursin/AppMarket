package top.app.market.platform

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import java.util.Locale

@SuppressLint("StaticFieldLeak")
object AppStrings {
    private var appContext: Context? = null
    private var cachedLocale: Locale? = null
    private var localizedContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    @Synchronized
    fun get(resId: Int, vararg args: Any?): String {
        val base = appContext ?: return "string#$resId"
        val locale = Locale.getDefault()
        val context = if (locale == cachedLocale && localizedContext != null) {
            localizedContext!!
        } else {
            val config = Configuration(base.resources.configuration)
            config.setLocale(locale)
            base.createConfigurationContext(config).also {
                cachedLocale = locale
                localizedContext = it
            }
        }
        return context.getString(resId, *args)
    }
}
