package top.app.market.install

import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import top.app.market.data.install.platform.ExternalInstallerLauncher
import top.app.market.data.install.platform.InstallStatusIntentFactory
import top.app.market.data.install.platform.InstallTaskLauncher

val androidInstallPlatformModule = module {
    singleOf(::InstallTaskLauncherImpl) { bind<InstallTaskLauncher>() }
    singleOf(::InstallStatusIntentFactoryImpl) { bind<InstallStatusIntentFactory>() }
    singleOf(::ExternalInstallerLauncherImpl) { bind<ExternalInstallerLauncher>() }
    singleOf(::XmsfFirewallGate)
    singleOf(::NotificationIconLoader)
    singleOf(::InstallNotificationCoordinator)
    singleOf(::UpdateNotificationCoordinator)
}
