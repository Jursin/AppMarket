package top.app.market.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import top.app.market.R
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.AppSource.OPPO
import top.app.market.domain.model.market.AppSource.SAMSUNG
import top.app.market.domain.model.profile.MarketProfile
import top.app.market.domain.model.profile.ProfileSource
import top.app.market.domain.model.profile.ProfileTemplate
import top.app.market.platform.UiPlatform
import top.app.market.ui.component.AppButton
import top.app.market.ui.component.AppTextButton
import top.app.market.ui.component.CardCornerRadius
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.component.deferredTopPadding
import top.app.market.ui.util.appSourceLabel
import top.app.market.viewmodel.DeviceProfileViewModel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassScrollableTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val TabRowBottomPadding = 6.dp

@Composable
fun DeviceProfileScreen(
    viewModel: DeviceProfileViewModel,
    onBack: () -> Unit,
) {
    val uiPlatform = koinInject<UiPlatform>()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val templateNames by viewModel.templateNames.collectAsStateWithLifecycle()
    val overriddenFields by viewModel.overriddenFields.collectAsStateWithLifecycle()
    val canUseDevice by viewModel.canUseDevice.collectAsStateWithLifecycle()
    val oppoRequestContext by viewModel.oppoRequestContext.collectAsStateWithLifecycle()
    val samsungRequestContext by viewModel.samsungRequestContext.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val showSaveTemplateDialog by viewModel.showSaveTemplateDialog.collectAsStateWithLifecycle()
    var deleteTemplateSource by remember { mutableStateOf<AppSource?>(null) }
    val savedMsg = stringResource(R.string.saved)
    val customLabel = stringResource(R.string.profile_source_custom)
    val presetLabel = stringResource(R.string.profile_source_preset)
    val oppoRequestValues = listOf(
        "user-region" to oppoRequestContext.userRegion,
        "system-locale" to oppoRequestContext.systemLocale,
        "supported-locales" to oppoRequestContext.supportedLocales,
        "locale" to oppoRequestContext.locale,
    )
    val samsungRequestValues = listOf(
        "countryCode" to samsungRequestContext.countryCode,
        "lang" to samsungRequestContext.language,
        "mcc" to samsungRequestContext.mcc,
        "mnc" to samsungRequestContext.mnc,
        "csc" to samsungRequestContext.csc,
    )
    val editableSources = DeviceProfileViewModel.EDITABLE_SOURCES
    val tabs = editableSources.map { appSourceLabel(it) }
    val pagerState = rememberPagerState(initialPage = 0) { editableSources.size }
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    if (editableSources.any { profiles[it] == null }) {
        MarketScaffold(title = stringResource(R.string.device_profile), onBack = onBack) { innerPadding, _, _ ->
            LoadingBox(Modifier.fillMaxSize().padding(innerPadding))
        }
        return
    }

    val backdrop = rememberBlurBackdrop()

    // 页面切换后旧页仍组合在 pager 里，焦点会留在它的输入框上；切页时统一清掉。
    LaunchedEffect(pagerState.currentPage) {
        focusManager.clearFocus()
    }

    MarketScaffold(
        title = stringResource(R.string.device_profile),
        onBack = onBack,
        backdrop = backdrop,
        bottomContent = { scrollBehavior ->
            // Top bar expanded: extra breathing room above the tabs; collapsed: flush with the bar.
            val dynamicTopPadding = remember(scrollBehavior) {
                { PageVerticalPadding * (1f - scrollBehavior.state.collapsedFraction) }
            }
            Column(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = TabRowBottomPadding)
                    .deferredTopPadding(dynamicTopPadding),
            ) {
                GlassScrollableTabRow(
                    tabs = tabs,
                    selectedIndex = pagerState.currentPage,
                    onSelect = { index ->
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(
                                page = index,
                                animationSpec = PagerNavigationSpringSpec,
                            )
                        }
                    },
                    backdrop = backdrop,
                    colors = GlassTabRowDefaults.primaryColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) { innerPadding, backdropModifier, scrollBehavior ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().then(backdropModifier),
            overscrollEffect = null,
            userScrollEnabled = false,
            pageNestedScrollConnection = PagerGestureNestedScrollConnection,
        ) { page ->
            val appSource = editableSources[page]
            DeviceProfileSourcePage(
                viewModel = viewModel,
                appSource = appSource,
                profile = profiles[appSource] ?: return@HorizontalPager,
                source = sources[appSource] ?: ProfileSource.PRESET,
                overridden = overriddenFields[appSource].orEmpty(),
                selectedTemplate = templateNames[appSource],
                templates = templates,
                canUseDevice = canUseDevice[appSource] == true,
                customLabel = customLabel,
                presetLabel = presetLabel,
                deviceLabel = deviceLabel(appSource),
                oppoRequestValues = oppoRequestValues,
                samsungRequestValues = samsungRequestValues,
                hasCustomRequestContext = appSource == SAMSUNG &&
                        DeviceProfileViewModel.hasCustomSamsungRequestContext(
                            samsungRequestContext,
                        ),
                innerPadding = innerPadding,
                scrollBehavior = scrollBehavior,
                backdrop = backdrop,
                onSave = {
                    viewModel.save(appSource)
                    uiPlatform.showToast(savedMsg)
                },
                onSaveTemplate = { viewModel.setShowSaveTemplateDialog(appSource) },
                onRequestDeleteTemplate = { deleteTemplateSource = appSource },
            )
        }
    }

    SaveTemplateDialog(
        show = showSaveTemplateDialog != null,
        defaultName = viewModel.defaultTemplateName(),
        backdrop = backdrop,
        onDismiss = { viewModel.setShowSaveTemplateDialog(null) },
        onSave = { name ->
            showSaveTemplateDialog?.let { viewModel.saveTemplate(name, it) }
            uiPlatform.showToast(savedMsg)
        },
    )
    val deleteTemplateName = deleteTemplateSource?.let { templateNames[it] }
    DeleteTemplateDialog(
        show = deleteTemplateSource != null && deleteTemplateName != null,
        templateName = deleteTemplateName.orEmpty(),
        backdrop = backdrop,
        onDismiss = { deleteTemplateSource = null },
        onDelete = { name ->
            viewModel.deleteTemplate(name)
            deleteTemplateSource = null
        },
    )
}

private fun profileFieldLabelRes(name: String): Int? = when (name) {
    "co", "countryCode" -> R.string.profile_field_country
    "la", "language", "lang" -> R.string.profile_field_language
    "lo" -> R.string.profile_field_region
    "user-region" -> R.string.profile_field_user_region
    "system-locale" -> R.string.profile_field_system_locale
    "supported-locales" -> R.string.profile_field_supported_locales
    "locale" -> R.string.profile_field_locale
    "cpuArchitecture" -> R.string.profile_field_cpu_arch
    "cpu" -> R.string.profile_field_cpu
    "device" -> R.string.profile_field_device
    "model" -> R.string.profile_field_model
    "spreadModelName" -> R.string.profile_field_marketing_name
    "os" -> R.string.profile_field_os
    "osV2", "osVer" -> R.string.profile_field_os_version
    "androidVersion" -> R.string.profile_field_android_version
    "androidApiVersion" -> R.string.profile_field_android_api_version
    "sdk" -> R.string.profile_field_sdk_version
    "resolution" -> R.string.profile_field_resolution
    "densityDpi" -> R.string.profile_field_density_dpi
    "densityScaleFactor" -> R.string.profile_field_density_scale
    "dpi" -> R.string.profile_field_dpi
    "miuiBigVersionCode" -> R.string.profile_field_miui_version_code
    "miuiBigVersionName" -> R.string.profile_field_miui_version_name
    "osBigVersionCode" -> R.string.profile_field_os_version_code
    "osBigVersionName" -> R.string.profile_field_os_version_name
    "marketVersion" -> R.string.profile_field_market_version
    "pageConfigVersion" -> R.string.profile_field_page_config_version
    "webResVersion" -> R.string.profile_field_web_res_version
    "hybridFrameworkVersion" -> R.string.profile_field_hybrid_version
    "buildId" -> R.string.profile_field_build_id
    "instanceId" -> R.string.profile_field_instance_id
    "hasGMSCore" -> R.string.profile_field_has_gms
    "supportGms" -> R.string.profile_field_support_gms
    "supportedIslandVersion" -> R.string.profile_field_island_version
    "hman" -> R.string.profile_field_manufacturer
    "htype" -> R.string.profile_field_device_type
    "deliveryCountry" -> R.string.profile_field_delivery_country
    "roamingCountry" -> R.string.profile_field_roaming_country
    "magicVersion" -> R.string.profile_field_magic_version
    "apkVer" -> R.string.profile_field_apk_version
    "apkVerName" -> R.string.profile_field_apk_version_name
    "terminalType" -> R.string.profile_field_terminal_type
    "mcc" -> R.string.profile_field_mcc
    "mnc" -> R.string.profile_field_mnc
    "csc" -> R.string.profile_field_csc
    else -> null
}

@Composable
private fun profileFieldLabel(name: String): String =
    profileFieldLabelRes(name)?.let { stringResource(it) } ?: name

@Composable
private fun ProfileTextField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    key(value) {
        val textState = rememberTextFieldState(initialText = value)
        val currentOnValueChange by rememberUpdatedState(onValueChange)
        LaunchedEffect(textState) {
            snapshotFlow { textState.text.toString() }
                .distinctUntilChanged()
                .drop(1)
                .collect { text -> currentOnValueChange(text) }
        }
        GlassTextField(
            state = textState,
            label = label,
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = modifier,
        )
    }
}

@Composable
private fun DeviceProfileSourcePage(
    viewModel: DeviceProfileViewModel,
    appSource: AppSource,
    profile: MarketProfile,
    source: ProfileSource,
    overridden: Set<String>,
    selectedTemplate: String?,
    templates: List<ProfileTemplate>,
    canUseDevice: Boolean,
    customLabel: String,
    presetLabel: String,
    deviceLabel: String,
    oppoRequestValues: List<Pair<String, String>>,
    samsungRequestValues: List<Pair<String, String>>,
    hasCustomRequestContext: Boolean,
    innerPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    backdrop: Backdrop?,
    onSave: () -> Unit,
    onSaveTemplate: () -> Unit,
    onRequestDeleteTemplate: () -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .scrollEndHaptic()
            .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(
            start = innerPadding.calculateStartPadding(layoutDirection) + 12.dp,
            end = innerPadding.calculateEndPadding(layoutDirection) + 12.dp,
            top = innerPadding.calculateTopPadding() + PageVerticalPadding - TabRowBottomPadding,
            bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
        ),
    ) {
        item(key = "source") {
            Card(modifier = Modifier.fillMaxWidth(), cornerRadius = CardCornerRadius) {
                val templateNamesForSource = templates.map { it.name }
                val sourceItems = buildList {
                    add(customLabel)
                    add(presetLabel)
                    addAll(templateNamesForSource)
                    if (canUseDevice) add(deviceLabel)
                }
                val selectedTemplateIndex = selectedTemplate?.let { name ->
                    templateNamesForSource.indexOf(name).takeIf { it >= 0 }?.plus(2)
                }
                val selectedIndex = when {
                    hasCustomRequestContext || overridden.isNotEmpty() -> 0
                    selectedTemplateIndex != null -> selectedTemplateIndex
                    source == ProfileSource.DEVICE && canUseDevice -> sourceItems.lastIndex
                    else -> 1
                }
                GlassDropdownPreference(
                    backdrop = backdrop,
                    title = stringResource(R.string.profile_source),
                    items = sourceItems,
                    selectedIndex = selectedIndex,
                    onSelectedIndexChange = { itemIndex ->
                        when {
                            itemIndex == 0 -> viewModel.useCustom(appSource)
                            itemIndex == 1 -> viewModel.setSource(ProfileSource.PRESET, appSource)
                            itemIndex in 2 until 2 + templateNamesForSource.size ->
                                viewModel.applyTemplate(templateNamesForSource[itemIndex - 2], appSource)

                            canUseDevice && itemIndex == sourceItems.lastIndex ->
                                viewModel.setSource(ProfileSource.DEVICE, appSource)
                        }
                    },
                )
            }
        }
        if (appSource == OPPO) {
            items(oppoRequestValues, key = { "oppo-header-${it.first}" }) { [name, value] ->
                ProfileTextField(
                    value = value,
                    onValueChange = { viewModel.updateOppoRequestContext(name, it) },
                    label = profileFieldLabel(name),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (appSource == SAMSUNG) {
            items(samsungRequestValues, key = { "samsung-header-${it.first}" }) { [name, value] ->
                ProfileTextField(
                    value = value,
                    onValueChange = { viewModel.updateSamsungRequestContext(name, it) },
                    label = profileFieldLabel(name),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        items(DeviceProfileViewModel.fieldsFor(appSource), key = { it }) { name ->
            ProfileTextField(
                value = DeviceProfileViewModel.valueOf(profile, name),
                onValueChange = { viewModel.update(appSource, name, it) },
                label = profileFieldLabel(name),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item(key = "save") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton(
                    text = stringResource(R.string.save),
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth(),
                )
                AppTextButton(
                    text = stringResource(R.string.profile_save_template),
                    onClick = onSaveTemplate,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (selectedTemplate != null) {
                    AppTextButton(
                        text = stringResource(R.string.delete),
                        colors = ButtonDefaults.textButtonColors(
                            textColor = MiuixTheme.colorScheme.error,
                        ),
                        onClick = onRequestDeleteTemplate,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun deviceLabel(appSource: AppSource): String = stringResource(
    if (appSource == OPPO) {
        R.string.profile_source_current_device
    } else {
        R.string.profile_source_device
    }
)

@Composable
private fun SaveTemplateDialog(
    show: Boolean,
    defaultName: String,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val nameState = rememberTextFieldState()
    LaunchedEffect(show, defaultName) {
        if (show) nameState.setTextAndPlaceCursorAtEnd(defaultName)
    }
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.profile_save_template),
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.heightIn(max = 260.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassTextField(
                state = nameState,
                label = stringResource(R.string.profile_template_name),
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                GlassDialogButton(
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss,
                ) {
                    Text(text = stringResource(R.string.cancel), style = MiuixTheme.textStyles.button)
                }
                Spacer(Modifier.width(12.dp))
                GlassDialogButton(
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                    enabled = nameState.text.toString().isNotBlank(),
                    onClick = { onSave(nameState.text.toString()) },
                ) {
                    Text(text = stringResource(R.string.save), style = MiuixTheme.textStyles.button)
                }
            }
        }
    }
}

@Composable
private fun DeleteTemplateDialog(
    show: Boolean,
    templateName: String,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onDelete: (String) -> Unit,
) {
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.delete),
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.profile_delete_template_confirm, templateName),
                color = MiuixTheme.colorScheme.onSurface,
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                GlassDialogButton(
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss,
                ) {
                    Text(text = stringResource(R.string.cancel), style = MiuixTheme.textStyles.button)
                }
                Spacer(Modifier.width(12.dp))
                GlassDialogButton(
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Destructive,
                    onClick = { onDelete(templateName) },
                ) {
                    Text(text = stringResource(R.string.delete), style = MiuixTheme.textStyles.button)
                }
            }
        }
    }
}
