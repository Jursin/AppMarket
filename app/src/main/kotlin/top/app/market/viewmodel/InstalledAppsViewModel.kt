package top.app.market.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import top.app.market.domain.exception.InstalledPackagesUnavailableException
import top.app.market.domain.model.installed.InstalledPackage
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.repository.InstalledPackagesRepository
import top.app.market.domain.repository.PackageRepository
import top.app.market.domain.repository.UpdatePreferencesRepository

enum class InstalledAppType {
    USER,
    SYSTEM,
}

enum class InstalledSortMode {
    NAME,
    PACKAGE,
    APK_SIZE,
    FIRST_INSTALL_TIME,
    LAST_UPDATE_TIME,
}

@Immutable
data class InstalledAppsUiState(
    val loading: Boolean = true,
    val appListPermissionRequired: Boolean = false,
    val loadFailed: Boolean = false,
    val query: String = "",
    val appType: InstalledAppType = InstalledAppType.USER,
    val sortMode: InstalledSortMode = InstalledSortMode.NAME,
    val reverseOrder: Boolean = false,
    val preferredSource: AppSource = AppSource.XIAOMI,
    val apps: List<InstalledPackage> = emptyList(),
)

private data class RawInstalledApps(
    val loading: Boolean = true,
    val appListPermissionRequired: Boolean = false,
    val loadFailed: Boolean = false,
    val all: List<InstalledPackage> = emptyList(),
)

private data class FilteredInstalledApps(
    val loading: Boolean,
    val appListPermissionRequired: Boolean,
    val loadFailed: Boolean,
    val query: String,
    val appType: InstalledAppType,
    val sortMode: InstalledSortMode,
    val reverseOrder: Boolean,
    val apps: List<InstalledPackage>,
)

class InstalledAppsViewModel(
    private val installedPackages: InstalledPackagesRepository,
    private val packages: PackageRepository,
    prefs: UpdatePreferencesRepository,
) : ViewModel() {

    private val _raw = MutableStateFlow(RawInstalledApps())
    private val _query = MutableStateFlow("")
    private val _appType = MutableStateFlow(InstalledAppType.USER)
    private val _sortMode = MutableStateFlow(InstalledSortMode.NAME)
    private val _reverseOrder = MutableStateFlow(false)
    private var loadJob: Job? = null

    private val filteredState = combine(
        _raw,
        _query,
        _appType,
        _sortMode,
        _reverseOrder,
    ) { raw, query, appType, sortMode, reverseOrder ->
        val trimmed = query.trim()
        val visibleByType = raw.all.filter { pkg ->
            when (appType) {
                InstalledAppType.USER -> !pkg.isSystemApp
                InstalledAppType.SYSTEM -> pkg.isSystemApp
            }
        }
        val filtered = if (trimmed.isEmpty()) {
            visibleByType
        } else {
            visibleByType.filter { pkg ->
                pkg.displayName.contains(trimmed, ignoreCase = true) ||
                    pkg.packageName.contains(trimmed, ignoreCase = true)
            }
        }
        val comparator = when (sortMode) {
            InstalledSortMode.NAME -> compareBy<InstalledPackage> {
                it.displayName.ifBlank { it.packageName }.lowercase()
            }.thenBy { it.packageName }

            InstalledSortMode.PACKAGE -> compareBy { it.packageName }
            InstalledSortMode.APK_SIZE -> compareBy<InstalledPackage> { it.apkSizeBytes }
                .thenBy { it.packageName }

            InstalledSortMode.FIRST_INSTALL_TIME -> compareBy<InstalledPackage> { it.firstInstallTime }
                .thenBy { it.packageName }

            InstalledSortMode.LAST_UPDATE_TIME -> compareBy<InstalledPackage> { it.lastUpdateTime }
                .thenBy { it.packageName }
        }
        FilteredInstalledApps(
            loading = raw.loading,
            appListPermissionRequired = raw.appListPermissionRequired,
            loadFailed = raw.loadFailed,
            query = query,
            appType = appType,
            sortMode = sortMode,
            reverseOrder = reverseOrder,
            apps = if (reverseOrder) {
                filtered.sortedWith(comparator.reversed())
            } else {
                filtered.sortedWith(comparator)
            },
        )
    }

    val uiState: StateFlow<InstalledAppsUiState> =
        combine(filteredState, prefs.updateSource) { filtered, updateSource ->
            InstalledAppsUiState(
                loading = filtered.loading,
                appListPermissionRequired = filtered.appListPermissionRequired,
                loadFailed = filtered.loadFailed,
                query = filtered.query,
                appType = filtered.appType,
                sortMode = filtered.sortMode,
                reverseOrder = filtered.reverseOrder,
                preferredSource = updateSource,
                apps = filtered.apps,
            )
        }
            .stateIn(viewModelScope, SharingStarted.Eagerly, InstalledAppsUiState())

    init {
        reload(showLoading = true)
        viewModelScope.launch {
            packages.changes.collect {
                reload(showLoading = false)
            }
        }
    }

    fun reload(showLoading: Boolean = true, fresh: Boolean = false) {
        loadJob?.cancel()
        if (showLoading) {
            _raw.update { it.copy(loading = true, appListPermissionRequired = false, loadFailed = false) }
        }
        loadJob = viewModelScope.launch {
            try {
                _raw.value = RawInstalledApps(
                    loading = false,
                    appListPermissionRequired = false,
                    loadFailed = false,
                    all = if (fresh) installedPackages.freshInstalled() else installedPackages.installed(),
                )
            } catch (_: InstalledPackagesUnavailableException) {
                _raw.value = RawInstalledApps(
                    loading = false,
                    appListPermissionRequired = true,
                    loadFailed = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _raw.value = RawInstalledApps(
                    loading = false,
                    appListPermissionRequired = false,
                    loadFailed = true,
                )
            }
        }
    }

    fun setQuery(query: String) {
        _query.value = query
    }

    fun setAppType(type: InstalledAppType) {
        _appType.value = type
    }

    fun setSortMode(mode: InstalledSortMode) {
        _sortMode.value = mode
    }

    fun setReverseOrder(reverse: Boolean) {
        _reverseOrder.value = reverse
    }
}
