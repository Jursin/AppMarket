package top.app.market

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import io.ktor.client.HttpClient
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.lsposed.hiddenapibypass.HiddenApiBypass
import top.app.market.data.platform.DebugLogging
import top.app.market.di.dataModules
import top.app.market.di.uiPlatformModule
import top.app.market.di.viewModelModule
import top.app.market.domain.repository.DownloadRepository
import top.app.market.install.InstallNotificationCoordinator
import top.app.market.install.InstallPackageChangedReceiver
import top.app.market.install.UpdateNotificationCoordinator
import top.app.market.install.androidInstallPlatformModule
import top.app.market.platform.AppStrings
import top.app.market.platform.UpdateCheckSignals
import top.app.market.platform.setupImageLoader

class MarketApplication : Application(), KoinComponent {
    private val downloads: DownloadRepository by inject()
    private val notifications: InstallNotificationCoordinator by inject()
    private val updateNotifications: UpdateNotificationCoordinator by inject()
    private val httpClient: HttpClient by inject()
    private val packageChangedReceiver = InstallPackageChangedReceiver()

    override fun onCreate() {
        super.onCreate()
        DebugLogging.enabled = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        AppStrings.initialize(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            HiddenApiBypass.addHiddenApiExemptions("")
        }
        val applicationModule = module {
            single<Context> { this@MarketApplication.applicationContext }
        }
        startKoin {
            modules(
                applicationModule,
                androidInstallPlatformModule,
                *dataModules.toTypedArray(),
                uiPlatformModule,
                viewModelModule,
            )
        }
        setupImageLoader(httpClient)
        registerPackageChangedReceiver()
        registerNetworkCallback()
        // Eagerly construct the download graph so persisted task and update-history
        // reconciliation also run when the user has not opened a download screen.
        downloads
        // Eagerly start the notification coordinators so they observe install progress
        // and background update findings from process start, independent of any UI.
        notifications
        updateNotifications
    }

    private fun registerNetworkCallback() {
        val manager = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                UpdateCheckSignals.notifyBackground()
            }

            override fun onLost(network: Network) {
                // 断开时不检查，等 onAvailable 恢复时再查
            }
        }
        runCatching { manager.registerDefaultNetworkCallback(callback) }.let { }
    }

    private fun registerPackageChangedReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_FULLY_REMOVED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packageChangedReceiver, filter, RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(packageChangedReceiver, filter)
        }
    }
}
