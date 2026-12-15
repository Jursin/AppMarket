package top.app.market.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import top.app.market.R
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.market.AppCategory
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.AppSubCategory
import top.app.market.domain.model.market.CategoryOption
import top.app.market.domain.model.market.GameRanking
import top.app.market.domain.model.market.GameSubCategory
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.isDownloadBlocked
import top.app.market.domain.repository.DownloadRepository
import top.app.market.domain.repository.MarketSourceRepository
import top.app.market.domain.repository.PackageRepository
import top.app.market.domain.repository.UpdatePreferencesRepository
import top.app.market.platform.UiPlatform
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.model.SearchResultItem
import top.app.market.ui.model.actionKind
import top.app.market.ui.model.withInstalledVersion

@Immutable
data class CategoryUiState(
    val items: List<SearchResultItem> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val errorMessage: String = "",
    val epoch: Int = 0,
)

/** 当前选中的子分类 / 榜单 / 动态大类；各分区只读取与自己相关的那一项。 */
@Immutable
data class CategorySelection(
    val appSubCategory: AppSubCategory = AppSubCategory.TOOLS,
    val gameRanking: GameRanking = GameRanking.HOT,
    val gameSubCategory: GameSubCategory = GameSubCategory.ALL,
    /** 来源动态提供的大类 id（OPPO）；选项加载完成前为 null，之后默认选第一项。 */
    val appOption: String? = null,
    val gameOption: String? = null,
)

/** 分区列表的加载键：应用按子分类、游戏按榜单（TapTap）/ 细分类（小米）/ 动态大类（OPPO）各自独立翻页与缓存。 */
data class CategoryKey(
    val category: AppCategory,
    val subCategory: AppSubCategory?,
    val ranking: GameRanking?,
    val gameSubCategory: GameSubCategory?,
    val option: String?,
)

private fun sectionKey(category: AppCategory, selection: CategorySelection): CategoryKey = when (category) {
    AppCategory.APPS -> CategoryKey(category, selection.appSubCategory, null, null, selection.appOption)
    AppCategory.GAMES ->
        CategoryKey(category, null, selection.gameRanking, selection.gameSubCategory, selection.gameOption)
}

/** 取指定分区状态，尚未加载时为空状态。 */
fun Map<CategoryKey, CategoryUiState>.of(category: AppCategory, selection: CategorySelection): CategoryUiState =
    this[sectionKey(category, selection)] ?: CategoryUiState()

class CategoryViewModel(
    private val sources: MarketSourceRepository,
    private val prefs: UpdatePreferencesRepository,
    private val packages: PackageRepository,
    private val downloads: DownloadRepository,
    private val uiPlatform: UiPlatform,
) : ViewModel() {
    val categorySource: StateFlow<AppSource> = prefs.categorySource

    private val _selection = MutableStateFlow(CategorySelection())
    val selection: StateFlow<CategorySelection> = _selection.asStateFlow()

    /** 来源动态提供的分类选项；key 缺失 = 尚未加载，空列表 = 该来源没有动态选项。 */
    private val _options = MutableStateFlow<Map<AppCategory, List<CategoryOption>>>(emptyMap())
    val options: StateFlow<Map<AppCategory, List<CategoryOption>>> = _options.asStateFlow()
    private val optionJobs = mutableMapOf<AppCategory, Job>()

    private val sections = MutableStateFlow<Map<CategoryKey, CategoryUiState>>(emptyMap())
    val sectionStates: StateFlow<Map<CategoryKey, CategoryUiState>> = sections.asStateFlow()
    private val nextPage = mutableMapOf<CategoryKey, Int>()
    private val jobs = mutableMapOf<CategoryKey, Job>()
    private var activeSource = prefs.categorySource.value
    private var generation = 0L
    private val pendingDownloads = mutableSetOf<String>()
    private var installedRefreshJob: Job? = null

    val downloadStates: StateFlow<Map<String, DownloadState>> = downloads.states

    init {
        viewModelScope.launch {
            // 来源切换后旧列表全部作废
            prefs.categorySource.collectLatest { source ->
                if (source == activeSource) return@collectLatest
                activeSource = source
                generation++
                jobs.values.forEach(Job::cancel)
                jobs.clear()
                nextPage.clear()
                optionJobs.values.forEach(Job::cancel)
                optionJobs.clear()
                _options.value = emptyMap()
                _selection.update { it.copy(appOption = null, gameOption = null) }
                sections.value = emptyMap()
            }
        }
        viewModelScope.launch {
            packages.changes.collect { change ->
                sections.update { all ->
                    all.mapValues { [_, state] ->
                        state.copy(items = state.items.map { item ->
                            if (item.app.packageName != change.packageName) item
                            else item.withInstalledVersion(change.installedVersionCode ?: 0L, change.installedVersionName)
                        })
                    }
                }
            }
        }
    }

    fun selectGameRanking(value: GameRanking) = _selection.update { it.copy(gameRanking = value) }
    fun selectGameSubCategory(value: GameSubCategory) = _selection.update { it.copy(gameSubCategory = value) }
    fun selectSubCategory(value: AppSubCategory) = _selection.update { it.copy(appSubCategory = value) }
    fun selectOption(category: AppCategory, id: String) = _selection.update {
        if (category == AppCategory.APPS) it.copy(appOption = id) else it.copy(gameOption = id)
    }

    private fun keyOf(category: AppCategory) = sectionKey(category, _selection.value)

    /** 该来源提供动态选项（目前仅 OPPO）而本分区还没加载过选项。 */
    private fun needsOptions(category: AppCategory) =
        activeSource == AppSource.OPPO && _options.value[category] == null

    /** 先取选项并默认选第一项；选择变化会让界面重新调用 [ensureLoaded] 继续加载列表。 */
    private fun loadOptions(category: AppCategory) {
        if (optionJobs[category]?.isActive == true) return
        val source = activeSource
        val gen = generation
        val failedKey = keyOf(category)
        update(failedKey) { it.copy(errorMessage = "") }
        optionJobs[category] = viewModelScope.launch {
            val result = runCatchingCancellable { sources.categoryOptions(source, category) }
            if (gen != generation) return@launch
            val list = result.getOrNull()
            if (list == null) {
                update(failedKey) { it.copy(errorMessage = result.exceptionOrNull()?.message ?: uiPlatform.getString(R.string.err_load_failed)) }
                return@launch
            }
            _options.update { it + (category to list) }
            val first = list.firstOrNull()?.id ?: return@launch
            _selection.update { s ->
                if (category == AppCategory.APPS) s.copy(appOption = s.appOption ?: first)
                else s.copy(gameOption = s.gameOption ?: first)
            }
        }
    }

    /** 首次进入分区时加载第一页；已有数据或正在加载则忽略。 */
    fun ensureLoaded(category: AppCategory) {
        if (needsOptions(category)) {
            loadOptions(category)
            return
        }
        val key = keyOf(category)
        val state = sections.value[key]
        if (state != null && (state.items.isNotEmpty() || state.loading)) return
        load(key, replace = true)
    }

    /** 失败重试与下拉刷新共用：重载第一页，成功前保留现有列表。 */
    fun refresh(category: AppCategory) {
        if (needsOptions(category)) {
            refreshInstalledState()
            loadOptions(category)
        } else {
            load(keyOf(category), replace = true, freshInstalled = true)
        }
    }

    /** 切页 / 回到前台 / 下拉刷新时绕过缓存重查所有已加载条目的安装状态，不重新请求网络列表。 */
    fun refreshInstalledState() {
        val names = sections.value.values.flatMap { it.items }.map { it.app.packageName }.distinct()
        if (names.isEmpty()) return
        installedRefreshJob?.cancel()
        installedRefreshJob = viewModelScope.launch {
            val installed = runCatchingCancellable { packages.freshInstalledVersionCodes(names) }
                .getOrNull() ?: return@launch
            sections.update { all ->
                all.mapValues { [_, state] ->
                    state.copy(items = state.items.map { item ->
                        item.withInstalledVersion(installed[item.app.packageName] ?: 0L)
                    })
                }
            }
        }
    }

    fun loadMore(category: AppCategory) {
        val key = keyOf(category)
        val state = sections.value[key] ?: return
        if (state.loading || state.loadingMore || !state.hasMore || state.items.isEmpty()) return
        load(key, replace = false)
    }

    private fun load(key: CategoryKey, replace: Boolean, freshInstalled: Boolean = false) {
        if (jobs[key]?.isActive == true) return
        val source = activeSource
        val gen = generation
        if (replace) nextPage[key] = 0
        val page = nextPage[key] ?: 0
        update(key) { it.copy(loading = replace, loadingMore = !replace, errorMessage = "") }
        jobs[key] = viewModelScope.launch {
            val result = runCatchingCancellable {
                sources.categoryApps(
                    source = source,
                    category = key.category,
                    subCategory = key.subCategory ?: AppSubCategory.TOOLS,
                    ranking = key.ranking ?: GameRanking.HOT,
                    gameSubCategory = key.gameSubCategory ?: GameSubCategory.ALL,
                    optionId = key.option,
                    page = page,
                )
            }
            if (gen != generation) return@launch
            val fetched = result.getOrNull()
            if (fetched == null) {
                refreshInstalledState()
                update(key) {
                    it.copy(
                        loading = false,
                        loadingMore = false,
                        errorMessage = result.exceptionOrNull()?.message ?: uiPlatform.getString(R.string.err_load_failed),
                    )
                }
                return@launch
            }
            nextPage[key] = page + 1
            val existing = if (replace) emptyList() else sections.value[key]?.items.orEmpty()
            val known = existing.mapTo(HashSet()) { it.app.packageName }
            val incoming = resolveItems(fetched.items.filter { known.add(it.packageName) }, freshInstalled)
            if (gen != generation) return@launch
            update(key) {
                it.copy(
                    items = existing + incoming,
                    loading = false,
                    loadingMore = false,
                    hasMore = fetched.hasMore && fetched.items.isNotEmpty(),
                    epoch = if (replace) it.epoch + 1 else it.epoch,
                )
            }
        }
    }

    private fun update(key: CategoryKey, transform: (CategoryUiState) -> CategoryUiState) {
        sections.update { it + (key to transform(it[key] ?: CategoryUiState())) }
    }

    private suspend fun resolveItems(apps: List<MarketAppInfo>, freshInstalled: Boolean = false): List<SearchResultItem> {
        if (apps.isEmpty()) return emptyList()
        val names = apps.map { it.packageName }
        val installed = if (freshInstalled) {
            packages.freshInstalledVersionCodes(names)
        } else {
            packages.installedVersionCodes(names)
        }
        return apps.map { app ->
            val resolved = app.copy(installedVersionCode = installed[app.packageName] ?: 0L)
            SearchResultItem(resolved, resolved.actionKind())
        }
    }

    fun onAction(item: SearchResultItem) {
        when (item.actionKind) {
            AppActionKind.RESERVE -> Unit
            AppActionKind.OPEN -> {
                val app = item.app
                val opened = if (app.source.capabilities.prefersOpenLinkLaunch) {
                    packages.openLink(app.openLink) || packages.openApp(app.packageName)
                } else {
                    packages.openApp(app.packageName) || packages.openLink(app.openLink)
                }
                if (!opened) uiPlatform.showToast(app.displayName)
            }

            else -> download(item.app, item.actionKind == AppActionKind.UPDATE)
        }
    }

    fun download(app: MarketAppInfo, update: Boolean = false) {
        if (app.isDownloadBlocked()) return
        if (!pendingDownloads.add(app.packageName)) return
        viewModelScope.launch {
            try {
                runCatchingCancellable {
                    if (update) sources.downloadUpdateMeta(app.source, app)
                    else sources.downloadMeta(app.source, app)
                }
                    .onSuccess { downloads.start(it) }
                    .onFailure { uiPlatform.showToast(it.message ?: uiPlatform.getString(R.string.download_failed)) }
            } finally {
                pendingDownloads.remove(app.packageName)
            }
        }
    }

    fun installDownloaded(packageName: String) = downloads.install(packageName)
    fun cancelDownload(packageName: String) = downloads.cancel(packageName)
}
