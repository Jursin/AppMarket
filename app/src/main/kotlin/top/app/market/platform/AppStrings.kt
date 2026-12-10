package top.app.market.platform

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * 让无 Context 的数据层代码也能取到本地化字符串。
 * 基于 Locale.getDefault() 构建 configuration context，跟随应用内语言切换。
 */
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
