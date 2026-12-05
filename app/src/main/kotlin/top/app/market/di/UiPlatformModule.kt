package top.app.market.di

import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import top.app.market.platform.AndroidPermissionCoordinator
import top.app.market.platform.AndroidUiPlatform
import top.app.market.platform.UiPlatform

val uiPlatformModule = module {
    singleOf(::AndroidPermissionCoordinator)
    singleOf(::AndroidUiPlatform) { bind<UiPlatform>() }
}
