package top.app.market

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import top.app.market.domain.model.install.InstallUserAction
import top.app.market.domain.model.market.MarketLink
import top.app.market.domain.repository.DownloadRepository
import top.app.market.domain.repository.ProfileRepository
import top.app.market.domain.repository.ThemePreferencesRepository
import top.app.market.platform.UiPlatform
import top.app.market.ui.component.AppUpdateDialog
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.navigation.AppNavigation
import top.app.market.ui.theme.AppTheme
import top.app.market.ui.theme.LocalEnableBlur
import top.app.market.ui.util.AppLocaleProvider
import top.app.market.viewmodel.AppUpdateViewModel
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun App(
    externalDetailLink: MarketLink? = null,
    externalDetailQuery: String? = null,
    onExternalDetailConsumed: (MarketLink) -> Unit = {},
    externalSearchKeyword: String? = null,
    onExternalSearchConsumed: (String) -> Unit = {},
    externalOpenDownloads: Boolean = false,
    onExternalDownloadsConsumed: () -> Unit = {},
) {
    val profileStore = koinInject<ProfileRepository>()
    val downloads = koinInject<DownloadRepository>()
    val uiPlatform = koinInject<UiPlatform>()
    val themePrefs = koinInject<ThemePreferencesRepository>()
    val appLanguage by themePrefs.appLanguage.collectAsStateWithLifecycle()
    val themeColorMode by themePrefs.colorMode.collectAsStateWithLifecycle()
    val useMonet by themePrefs.useMonet.collectAsStateWithLifecycle()
    val themePaletteStyle by themePrefs.paletteStyle.collectAsStateWithLifecycle()
    val themeAccentColor by themePrefs.accentColor.collectAsStateWithLifecycle()
    val pureBlack by themePrefs.pureBlack.collectAsStateWithLifecycle()
    val enableBlur by themePrefs.enableBlur.collectAsStateWithLifecycle()
    val enablePredictiveBack by themePrefs.enablePredictiveBack.collectAsStateWithLifecycle()
    val pageScale by themePrefs.pageScale.collectAsStateWithLifecycle()
    val pendingUserAction by downloads.pendingUserAction.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    val failureMessage = (pendingUserAction as? InstallUserAction.InstallationFailed)?.message
    var retainedFailureMessage by remember { mutableStateOf("") }
    LaunchedEffect(failureMessage) {
        if (failureMessage != null) retainedFailureMessage = failureMessage
    }
    val settingsUnavailableMessage = stringResource(R.string.install_permission_settings_unavailable)
    val appUpdateViewModel = koinViewModel<AppUpdateViewModel>()
    val newRelease by appUpdateViewModel.newRelease.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    var patchAppliedNotice by remember { mutableStateOf<String?>(null) }
    var patchAppliedNoticeId by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        appUpdateViewModel.checkForUpdate(misc.VersionInfo.VERSION_NAME, manual = false)
    }
    LaunchedEffect(Unit) {
        downloads.deltaPatchApplied.collect { applied ->
            patchAppliedNotice = applied
            patchAppliedNoticeId++
        }
    }
    val patchAppliedMessage = patchAppliedNotice?.let {
        stringResource(R.string.installer_delta_patch_applied_toast, it)
    }
    LaunchedEffect(patchAppliedNoticeId) {
        if (patchAppliedMessage != null) uiPlatform.showToast(patchAppliedMessage)
    }
    LaunchedEffect(Unit) {
        try {
            profileStore.syncFromServerIfDue()
        } catch (_: Throwable) {
        }
    }
    AppTheme(
        colorMode = themeColorMode,
        useMonet = useMonet,
        paletteStyle = themePaletteStyle,
        accentColor = themeAccentColor,
        pureBlack = pureBlack,
    ) {
        AppLocaleProvider(localeTag = appLanguage) {
            val systemDensity = LocalDensity.current
            val scaledDensity = remember(systemDensity, pageScale) {
                Density(systemDensity.density * pageScale, systemDensity.fontScale)
            }
            CompositionLocalProvider(
                LocalContentColor provides MiuixTheme.colorScheme.onBackground,
                LocalDensity provides scaledDensity,
                LocalEnableBlur provides enableBlur,
            ) {
                val appBackdrop = rememberBlurBackdrop()
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (appBackdrop != null) Modifier.layerBackdrop(appBackdrop) else Modifier),
                    ) {
                        AppNavigation(
                            appUpdateViewModel = appUpdateViewModel,
                            predictiveBackEnabled = enablePredictiveBack,
                            externalDetailLink = externalDetailLink,
                            externalDetailQuery = externalDetailQuery,
                            onExternalDetailConsumed = onExternalDetailConsumed,
                            externalSearchKeyword = externalSearchKeyword,
                            onExternalSearchConsumed = onExternalSearchConsumed,
                            externalOpenDownloads = externalOpenDownloads,
                            onExternalDownloadsConsumed = onExternalDownloadsConsumed,
                        )
                    }
                    InstallFailureDialog(
                        show = failureMessage != null,
                        message = failureMessage ?: retainedFailureMessage,
                        backdrop = appBackdrop,
                        onDismiss = downloads::consumePendingUserAction,
                    )
                    UnknownSourcesPermissionDialog(
                        show = pendingUserAction == InstallUserAction.GrantUnknownSourcesPermission,
                        backdrop = appBackdrop,
                        onDismiss = downloads::consumePendingUserAction,
                        onOpenSettings = {
                            downloads.consumePendingUserAction()
                            if (!uiPlatform.openUnknownSourcesSettings()) {
                                uiPlatform.showToast(settingsUnavailableMessage)
                            }
                        },
                    )
                    AppUpdateDialog(
                        releaseInfo = newRelease,
                        backdrop = appBackdrop,
                        onDownload = { uriHandler.openUri(it) },
                        onDismiss = appUpdateViewModel::dismissUpdate,
                    )
                }
            }
        }
    }
}

@Composable
private fun InstallFailureDialog(
    show: Boolean,
    message: String,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
) {
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.install_failed_title),
        onDismissRequest = onDismiss,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SelectionContainer(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = message,
                    color = MiuixTheme.colorScheme.onSurface,
                )
            }
            GlassDialogButton(
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
                onClick = onDismiss,
            ) {
                Text(text = stringResource(R.string.confirm), style = MiuixTheme.textStyles.button)
            }
        }
    }
}

@Composable
private fun UnknownSourcesPermissionDialog(
    show: Boolean,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.install_permission_title),
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.install_permission_message),
                color = MiuixTheme.colorScheme.onSurface,
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                GlassDialogButton(
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss,
                ) {
                    Text(text = stringResource(R.string.cancel), style = MiuixTheme.textStyles.button)
                }
                Spacer(Modifier.width(16.dp))
                GlassDialogButton(
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                    onClick = onOpenSettings,
                ) {
                    Text(text = stringResource(R.string.go_to_settings), style = MiuixTheme.textStyles.button)
                }
            }
        }
    }
}

