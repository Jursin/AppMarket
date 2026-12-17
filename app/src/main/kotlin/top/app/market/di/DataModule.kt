package top.app.market.di

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import top.app.market.data.download.RecordingDownloadRepositoryImpl
import top.app.market.data.platform.debugLog
import top.app.market.data.remote.appchina.AppchinaApi
import top.app.market.data.remote.appchina.AppchinaApiConfig
import top.app.market.data.remote.box7723.Box7723Api
import top.app.market.data.remote.box7723.Box7723ApiConfig
import top.app.market.data.remote.coolapk.CoolApkApi
import top.app.market.data.remote.fdroid.FDroidApi
import top.app.market.data.remote.fdroid.FDroidApiConfig
import top.app.market.data.remote.game4399.Game4399Api
import top.app.market.data.remote.googleplay.GooglePlayApi
import top.app.market.data.remote.honor.HonorApi
import top.app.market.data.remote.honor.HonorProtocol
import top.app.market.data.remote.huawei.HuaweiApi
import top.app.market.data.remote.huawei.HuaweiProtocol
import top.app.market.data.remote.kuaibao.KuaibaoApi
import top.app.market.data.remote.kuaibao.KuaibaoApiConfig
import top.app.market.data.remote.oppo.OppoApi
import top.app.market.data.remote.samsung.SamsungApi
import top.app.market.data.remote.taptap.TapTapApi
import top.app.market.data.remote.taptap.TapTapApiConfig
import top.app.market.data.remote.tencent.TencentApi
import top.app.market.data.remote.vivo.VivoApi
import top.app.market.data.remote.vivo.VivoUpdateApi
import top.app.market.data.remote.wandoujia.WandoujiaApi
import top.app.market.data.remote.wandoujia.WandoujiaApiConfig
import top.app.market.data.remote.xiaomi.UpdateInfoCache
import top.app.market.data.remote.xiaomi.XiaomiApi
import top.app.market.data.remote.xiaomi.XiaomiClient
import top.app.market.data.remote.xiaomi.XiaomiHttpClient
import top.app.market.data.repository.AnonymousAccountRepositoryImpl
import top.app.market.data.repository.AppchinaRepositoryImpl
import top.app.market.data.repository.AppUpdateRepositoryImpl
import top.app.market.data.repository.Box7723RepositoryImpl
import top.app.market.data.repository.CoolApkRepositoryImpl
import top.app.market.data.repository.FDroidRepositoryImpl
import top.app.market.data.repository.Game4399RepositoryImpl
import top.app.market.data.repository.GooglePlayRepositoryImpl
import top.app.market.data.repository.HonorRepositoryImpl
import top.app.market.data.repository.HuaweiRepositoryImpl
import top.app.market.data.repository.KuaibaoRepositoryImpl
import top.app.market.data.repository.MarketRepositoryImpl
import top.app.market.data.repository.MarketSourceRepositoryImpl
import top.app.market.data.repository.OppoRepositoryImpl
import top.app.market.data.repository.ProfileRepositoryImpl
import top.app.market.data.repository.SamsungRepositoryImpl
import top.app.market.data.repository.TapTapRepositoryImpl
import top.app.market.data.repository.TencentRepositoryImpl
import top.app.market.data.repository.VivoRepositoryImpl
import top.app.market.data.repository.WandoujiaRepositoryImpl
import top.app.market.data.store.SearchHistoryRepositoryImpl
import top.app.market.data.store.ThemePreferencesRepositoryImpl
import top.app.market.data.store.UpdateHistoryRepositoryImpl
import top.app.market.data.store.UpdatePreferencesRepositoryImpl
import top.app.market.domain.repository.AccountRepository
import top.app.market.domain.repository.AppchinaRepository
import top.app.market.domain.repository.AppUpdateRepository
import top.app.market.domain.repository.Box7723Repository
import top.app.market.domain.repository.CoolApkRepository
import top.app.market.domain.repository.DownloadRepository
import top.app.market.domain.repository.FDroidRepository
import top.app.market.domain.repository.Game4399Repository
import top.app.market.domain.repository.GooglePlayRepository
import top.app.market.domain.repository.HonorRepository
import top.app.market.domain.repository.HuaweiRepository
import top.app.market.domain.repository.KuaibaoRepository
import top.app.market.domain.repository.MarketRepository
import top.app.market.domain.repository.MarketSourceRepository
import top.app.market.domain.repository.OppoRepository
import top.app.market.domain.repository.ProfileRepository
import top.app.market.domain.repository.SamsungRepository
import top.app.market.domain.repository.SearchHistoryRepository
import top.app.market.domain.repository.TapTapRepository
import top.app.market.domain.repository.TencentRepository
import top.app.market.domain.repository.ThemePreferencesRepository
import top.app.market.domain.repository.UpdateHistoryRepository
import top.app.market.domain.repository.UpdatePreferencesRepository
import top.app.market.domain.repository.VivoRepository
import top.app.market.domain.repository.WandoujiaRepository

private val commonDataModule = module {
    single<CoroutineScope> {
        // 数据层后台协程的最后防线：存储/IO 异常记录日志而不是崩溃整个进程
        val handler = CoroutineExceptionHandler { _, error ->
            debugLog("DataScope") { "Uncaught exception in data scope: ${error.stackTraceToString()}" }
        }
        CoroutineScope(SupervisorJob() + Dispatchers.Default + handler)
    }
    single { Json { ignoreUnknownKeys = true; isLenient = true } }

    singleOf(::UpdatePreferencesRepositoryImpl) { bind<UpdatePreferencesRepository>() }
    singleOf(::ThemePreferencesRepositoryImpl) { bind<ThemePreferencesRepository>() }
    singleOf(::SearchHistoryRepositoryImpl) { bind<SearchHistoryRepository>() }
    singleOf(::UpdateHistoryRepositoryImpl) { bind<UpdateHistoryRepository>() }

    singleOf(::AnonymousAccountRepositoryImpl) { bind<AccountRepository>() }
    singleOf(::UpdateInfoCache)
    singleOf(::XiaomiClient)
    singleOf(::XiaomiHttpClient)
    singleOf(::XiaomiApi)
    singleOf(::ProfileRepositoryImpl) { bind<ProfileRepository>() }
    singleOf(::MarketRepositoryImpl) { bind<MarketRepository>() }
    singleOf(::VivoApi)
    singleOf(::VivoUpdateApi)
    singleOf(::VivoRepositoryImpl) { bind<VivoRepository>() }
    single { WandoujiaApiConfig() }
    singleOf(::WandoujiaApi)
    singleOf(::WandoujiaRepositoryImpl) { bind<WandoujiaRepository>() }
    singleOf(::OppoApi)
    singleOf(::OppoRepositoryImpl) { bind<OppoRepository>() }
    singleOf(::SamsungApi)
    singleOf(::SamsungRepositoryImpl) { bind<SamsungRepository>() }
    singleOf(::HonorProtocol)
    singleOf(::HonorApi)
    singleOf(::HonorRepositoryImpl) { bind<HonorRepository>() }
    singleOf(::HuaweiProtocol)
    singleOf(::HuaweiApi)
    singleOf(::HuaweiRepositoryImpl) { bind<HuaweiRepository>() }
    single { TapTapApiConfig() }
    singleOf(::TapTapApi)
    singleOf(::TapTapRepositoryImpl) { bind<TapTapRepository>() }
    single { Box7723ApiConfig() }
    singleOf(::Box7723Api)
    singleOf(::Box7723RepositoryImpl) { bind<Box7723Repository>() }
    single { FDroidApi(get(), FDroidApiConfig.FDroid) }
    single<FDroidRepository> { FDroidRepositoryImpl(get(), get(), get()) }
    single(named("izzy")) { FDroidApi(get(named("izzy")), FDroidApiConfig.IzzyOnDroid) }
    single<FDroidRepository>(named("izzy")) { FDroidRepositoryImpl(get(named("izzy")), get(), get()) }
    singleOf(::TencentApi)
    singleOf(::TencentRepositoryImpl) { bind<TencentRepository>() }
    singleOf(::CoolApkApi)
    singleOf(::CoolApkRepositoryImpl) { bind<CoolApkRepository>() }
    single { KuaibaoApiConfig() }
    singleOf(::KuaibaoApi)
    singleOf(::KuaibaoRepositoryImpl) { bind<KuaibaoRepository>() }
    single { AppchinaApiConfig() }
    singleOf(::AppchinaApi)
    singleOf(::AppchinaRepositoryImpl) { bind<AppchinaRepository>() }
    singleOf(::Game4399Api)
    singleOf(::Game4399RepositoryImpl) { bind<Game4399Repository>() }
    singleOf(::GooglePlayApi)
    singleOf(::GooglePlayRepositoryImpl) { bind<GooglePlayRepository>() }
    single<MarketSourceRepository> {
        MarketSourceRepositoryImpl(
            market = get(),
            vivo = get(),
            wandoujia = get(),
            oppo = get(),
            samsung = get(),
            honor = get(),
            huawei = get(),
            tapTap = get(),
            box7723 = get(),
            fdroid = get(),
            izzy = get(named("izzy")),
            googlePlay = get(),
            tencent = get(),
            coolApk = get(),
            kuaibao = get(),
            appchina = get(),
            game4399 = get(),
        )
    }
    singleOf(::AppUpdateRepositoryImpl) { bind<AppUpdateRepository>() }

    singleOf(::RecordingDownloadRepositoryImpl) { bind<DownloadRepository>() }
}


/** Complete data graph loaded by an application composition root. */
val dataModules: List<Module>
    get() = listOf(commonDataModule, platformDataModule)
