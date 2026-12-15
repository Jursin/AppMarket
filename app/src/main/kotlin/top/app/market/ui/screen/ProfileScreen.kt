package top.app.market.ui.screen

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.R
import top.app.market.ui.component.CardCornerRadius
import top.app.market.ui.component.CardItem
import top.app.market.ui.component.MainTabScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.groupedCardItems
import top.app.market.ui.navigation.Route
import top.app.market.viewmodel.UpdatesViewModel
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.icon.symbol.Update
import top.yukonga.miuix.kmp.icon.symbol.Waiting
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
    scrollToTopTrigger: Int = 0,
    appManagementSupported: Boolean = true,
    installationSupported: Boolean = true,
    onNavigateUpdates: () -> Unit,
    onNavigateSources: () -> Unit,
    onNavigateUpdateSettings: () -> Unit,
    onNavigateInstaller: () -> Unit,
    onNavigateInstalledApps: () -> Unit,
    onNavigateInstallHistory: () -> Unit,
    onNavigateAppearance: () -> Unit,
    onNavigateAbout: () -> Unit,
    onNavigateDeviceProfile: () -> Unit,
) {
    val updatesState by updatesViewModel.uiState.collectAsStateWithLifecycle()
    val updateCount = updatesState.updates.size
    val listState = rememberLazyListState()
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) listState.animateScrollToItem(0)
    }

    MainTabScaffold(
        title = stringResource(R.string.nav_profile),
    ) { topPadding, backdropModifier, scrollBehavior ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().then(backdropModifier).scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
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
                                    modifier = Modifier.padding(end = 8.dp).size(32.dp),
                                )
                            } else {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Help),
                                    contentDescription = stringResource(R.string.device_brand_icon),
                                    tint = MiuixTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(end = 8.dp).size(32.dp),
                                )
                            }
                        },
                    )
                }
            }
            if (appManagementSupported) {
                item(key = "app-shortcuts") {
                    Card(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp)
                            .fillMaxWidth(),
                        cornerRadius = CardCornerRadius,
                        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ShortcutTile(
                                icon = rememberSymbolPainter(MiuixIcons.Symbol.Update),
                                label = stringResource(R.string.updates_title),
                                badge = if (updateCount > 0) updateCount.toString() else null,
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateUpdates,
                            )
                            ShortcutTile(
                                icon = rememberSymbolPainter(MiuixIcons.Symbol.GridView),
                                label = stringResource(R.string.installed_apps),
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateInstalledApps,
                            )
                            ShortcutTile(
                                icon = rememberSymbolPainter(MiuixIcons.Symbol.Waiting),
                                label = stringResource(R.string.install_history),
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateInstallHistory,
                            )
                        }
                    }
                }
            }
            groupedCardItems(
                keyPrefix = "profileSettings",
                items = buildList {
                    add(CardItem("sources") {
                        ArrowPreference(
                            title = stringResource(R.string.profile_sources),
                            onClick = onNavigateSources,
                        )
                    })
                    if (appManagementSupported) {
                        add(CardItem("update-settings") {
                            ArrowPreference(
                                title = stringResource(R.string.update_settings),
                                onClick = onNavigateUpdateSettings,
                            )
                        })
                    }
                    if (installationSupported) {
                        add(CardItem("installer") {
                            ArrowPreference(
                                title = stringResource(R.string.installer_section),
                                onClick = onNavigateInstaller,
                            )
                        })
                    }
                    add(CardItem("appearance") {
                        ArrowPreference(
                            title = stringResource(R.string.theme),
                            onClick = onNavigateAppearance,
                        )
                    })
                },
            )
            groupedCardItems(
                keyPrefix = "profileAbout",
                outerTopPadding = 12.dp,
                items = listOf(
                    CardItem("about") {
                        ArrowPreference(
                            title = stringResource(R.string.about),
                            onClick = onNavigateAbout,
                        )
                    },
                ),
            )
        }
    }
}

/** Vertical icon-over-label tile used by the app shortcut card. */
@Composable
private fun ShortcutTile(
    icon: Painter,
    label: String,
    modifier: Modifier = Modifier,
    badge: String? = null,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // 为角标预留空间（右侧/顶部），使角标完整落在高亮区域内而不被裁切。
        Box(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp)) {
            Icon(
                painter = icon,
                contentDescription = label,
                tint = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.size(32.dp),
            )
            if (!badge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MiuixTheme.colorScheme.error),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badge,
                        color = MiuixTheme.colorScheme.onError,
                        style = MiuixTheme.textStyles.footnote2,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Text(
            text = label,
            color = MiuixTheme.colorScheme.onSurface,
            style = MiuixTheme.textStyles.main,
            textAlign = TextAlign.Center,
        )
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
