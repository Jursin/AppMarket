package top.app.market.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import top.app.market.ui.navigation.AppDetailPreloadManager
import top.app.market.viewmodel.AppDetailViewModel
import top.app.market.viewmodel.AppUpdateViewModel
import top.app.market.viewmodel.CategoryViewModel
import top.app.market.viewmodel.DeviceProfileViewModel
import top.app.market.viewmodel.DownloadingAppsViewModel
import top.app.market.viewmodel.HistoricalVersionsViewModel
import top.app.market.viewmodel.IgnoredAppsViewModel
import top.app.market.viewmodel.InstallHistoryViewModel
import top.app.market.viewmodel.InstalledAppsViewModel
import top.app.market.viewmodel.InstallerSettingsViewModel
import top.app.market.viewmodel.SearchViewModel
import top.app.market.viewmodel.ThemeSettingsViewModel
import top.app.market.viewmodel.UpdateHistoryViewModel
import top.app.market.viewmodel.UpdatesViewModel

val viewModelModule = module {
    single { AppDetailPreloadManager(get()) }
    viewModelOf(::UpdatesViewModel)
    viewModelOf(::ThemeSettingsViewModel)
    viewModelOf(::UpdateHistoryViewModel)
    viewModelOf(::InstallHistoryViewModel)
    viewModelOf(::SearchViewModel)
    viewModelOf(::DownloadingAppsViewModel)
    viewModelOf(::InstallerSettingsViewModel)
    viewModelOf(::InstalledAppsViewModel)
    viewModelOf(::IgnoredAppsViewModel)
    viewModelOf(::HistoricalVersionsViewModel)
    viewModelOf(::DeviceProfileViewModel)
    viewModelOf(::AppDetailViewModel)
    viewModelOf(::CategoryViewModel)
    viewModelOf(::AppUpdateViewModel)
}
