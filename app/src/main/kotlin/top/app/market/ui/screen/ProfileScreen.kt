package top.app.market.ui.screen

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.R
import top.app.market.ui.component.CardCornerRadius
import top.app.market.ui.component.CardSegmentContainer
import top.app.market.ui.component.MainTabScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.navigation.Route
import top.app.market.viewmodel.UpdatesViewModel
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun ProfileTab(
    updatesViewModel: UpdatesViewModel,
    bottomPadding: Dp,
    appManagementSupported: Boolean = true,
    installationSupported: Boolean = true,
    onNavigateUpdates: () -> Unit,
    onNavigateSources: () -> Unit,
    onNavigateUpdateSettings: () -> Unit,
    onNavigateInstaller: () -> Unit,
    onNavigateAppearance: () -> Unit,
    onNavigateAbout: () -> Unit,
    onNavigateDeviceProfile: () -> Unit,
) {
    val updatesState by updatesViewModel.uiState.collectAsStateWithLifecycle()
    val updateCount = updatesState.updates.size

    MainTabScaffold(
        title = stringResource(R.string.nav_profile),
    ) { topPadding, backdropModifier, scrollBehavior ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().then(backdropModifier).scrollEndHaptic().overScrollVertical()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = topPadding + PageVerticalPadding,
                bottom = bottomPadding + PageVerticalPadding,
            ),
        ) {
            item(key = "device") {
                val brand = remember { currentDeviceBrand() }
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                        .fillMaxWidth()
                        .navTransitionSource(
                            route = Route.DeviceProfile,
                            cornerRadius = CardCornerRadius,
                            containerColor = MiuixTheme.colorScheme.surfaceContainer,
                            sourceKey = "device-profile",
                        ),
                    cornerRadius = CardCornerRadius,
                    onClick = onNavigateDeviceProfile,
                    pressFeedbackType = PressFeedbackType.None,
                    showIndication = true,
                ) {
                    BasicComponent(
                        title = brand?.label ?: stringResource(R.string.device_brand_unknown),
                        summary = brand?.let { Build.MODEL.takeIf { model -> model.isNotBlank() } },
                        startAction = {
                            if (brand != null) {
                                Icon(
                                    painter = painterResource(brand.iconRes),
                                    contentDescription = stringResource(R.string.device_brand_icon),
                                    tint = Color.Unspecified,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                )
                            } else {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Help),
                                    contentDescription = stringResource(R.string.device_brand_icon),
                                    tint = MiuixTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                )
                            }
                        },
                    )
                }
            }
            if (appManagementSupported) {
                item(key = "app-updates") {
                    CardSegmentContainer(isFirst = true, isLast = true, modifier = Modifier.padding(bottom = 12.dp)) {
                        ArrowPreference(
                            title = stringResource(R.string.updates_title),
                            summary = if (updateCount > 0) {
                                stringResource(R.string.num_updates_pending, updateCount)
                            } else {
                                stringResource(R.string.no_updates)
                            },
                            onClick = onNavigateUpdates,
                        )
                    }
                }
            }
            item(key = "sources") {
                CardSegmentContainer(isFirst = true, isLast = false) {
                    ArrowPreference(
                        title = stringResource(R.string.profile_sources),
                        summary = stringResource(R.string.profile_sources_summary),
                        onClick = onNavigateSources,
                    )
                }
            }
            if (appManagementSupported) {
                item(key = "update-settings") {
                    CardSegmentContainer(isFirst = false, isLast = false) {
                        ArrowPreference(
                            title = stringResource(R.string.update_settings),
                            summary = stringResource(R.string.profile_update_settings_summary),
                            onClick = onNavigateUpdateSettings,
                        )
                    }
                }
            }
            if (installationSupported) {
                item(key = "installer") {
                    CardSegmentContainer(isFirst = false, isLast = false) {
                        ArrowPreference(
                            title = stringResource(R.string.installer_section),
                            summary = stringResource(R.string.installer_section_summary),
                            onClick = onNavigateInstaller,
                        )
                    }
                }
            }
            item(key = "appearance") {
                CardSegmentContainer(isFirst = false, isLast = true) {
                    ArrowPreference(
                        title = stringResource(R.string.theme),
                        summary = stringResource(R.string.theme_summary),
                        onClick = onNavigateAppearance,
                    )
                }
            }
            item(key = "about") {
                CardSegmentContainer(isFirst = true, isLast = true, modifier = Modifier.padding(top = 12.dp)) {
                    ArrowPreference(
                        title = stringResource(R.string.about),
                        summary = stringResource(R.string.about_summary),
                        onClick = onNavigateAbout,
                    )
                }
            }
        }
    }
}

private enum class DeviceBrand(val label: String, @DrawableRes val iconRes: Int) {
    HONOR("Honor", R.drawable.ic_brand_honor),
    HUAWEI("Huawei", R.drawable.ic_brand_huawei),
    IQOO("iQOO", R.drawable.ic_brand_iqoo),
    ONEPLUS("OnePlus", R.drawable.ic_brand_oneplus),
    OPPO("OPPO", R.drawable.ic_brand_oppo),
    POCO("POCO", R.drawable.ic_brand_poco),
    REALME("realme", R.drawable.ic_brand_realme),
    REDMI("Redmi", R.drawable.ic_brand_redmi),
    SAMSUNG("Samsung", R.drawable.ic_brand_samsung),
    VIVO("vivo", R.drawable.ic_brand_vivo),
    XIAOMI("Xiaomi", R.drawable.ic_brand_xiaomi),
}

private fun currentDeviceBrand(): DeviceBrand? {
    val keys = sequenceOf(Build.BRAND, Build.MANUFACTURER, Build.DEVICE, Build.MODEL)
        .map { it.trim().lowercase() }
        .toList()
    return when {
        keys.any { it == "honor" } -> DeviceBrand.HONOR
        keys.any { it == "huawei" } -> DeviceBrand.HUAWEI
        keys.any { it == "iqoo" || it.startsWith("iqoo") } -> DeviceBrand.IQOO
        keys.any { it == "oneplus" } -> DeviceBrand.ONEPLUS
        keys.any { it == "poco" || it.startsWith("poco") } -> DeviceBrand.POCO
        keys.any { it == "realme" } -> DeviceBrand.REALME
        keys.any { it == "redmi" || it.startsWith("redmi") } -> DeviceBrand.REDMI
        keys.any { it == "oppo" } -> DeviceBrand.OPPO
        keys.any { it == "samsung" } -> DeviceBrand.SAMSUNG
        keys.any { it == "vivo" || it.startsWith("vivo") } -> DeviceBrand.VIVO
        keys.any { it == "xiaomi" || it.startsWith("xiaomi") } -> DeviceBrand.XIAOMI
        else -> null
    }
}
