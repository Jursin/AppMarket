package top.app.market.platform

import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.Options
import io.ktor.client.HttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val INSTALLED_APP_ICON_SCHEME = "android-app-icon"

internal fun installedAppIconUri(packageName: String): String =
    "$INSTALLED_APP_ICON_SCHEME://$packageName"

/**
 * Registers Coil's singleton loader with the Koin-managed data-layer HTTP client.
 */
fun setupImageLoader(httpClient: HttpClient) {
    SingletonImageLoader.setSafe { context ->
        ImageLoader.Builder(context)
            .components {
                add(KtorNetworkFetcherFactory(httpClient = { httpClient }))
                add(InstalledAppIconFetcherFactory())
            }
            .apply { imageDiskCache()?.let(::diskCache) }
            .build()
    }
}

private class InstalledAppIconFetcherFactory : Fetcher.Factory<coil3.Uri> {
    override fun create(
        data: coil3.Uri,
        options: Options,
        imageLoader: ImageLoader,
    ): Fetcher? {
        if (data.scheme != INSTALLED_APP_ICON_SCHEME) return null
        val packageName = data.authority?.takeIf { it.isNotBlank() }
            ?: data.path?.trimStart('/')?.takeIf { it.isNotBlank() }
            ?: return null
        return InstalledAppIconFetcher(
            appContext = options.context.applicationContext,
            packageName = packageName,
        )
    }
}

private class InstalledAppIconFetcher(
    private val appContext: Context,
    private val packageName: String,
) : Fetcher {
    override suspend fun fetch(): ImageFetchResult? = withContext(Dispatchers.IO) {
        val drawable = runCatching { appContext.packageManager.getApplicationIcon(packageName) }.getOrNull()
            ?: return@withContext null
        ImageFetchResult(
            image = drawable.asImage(),
            isSampled = false,
            dataSource = DataSource.DISK,
        )
    }
}
