package top.app.market.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import top.app.market.R
import top.app.market.platform.UiPlatform
import top.app.market.ui.component.CardCornerRadius
import top.app.market.ui.component.blur.ColorBlendToken
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.component.blur.rememberBlurEnabled
import top.app.market.ui.component.effect.BgEffectBackground
import top.app.market.viewmodel.AppUpdateEvent
import top.app.market.viewmodel.AppUpdateViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun AboutScreen(
    updateViewModel: AppUpdateViewModel,
    onBack: () -> Unit = {},
    onOpenUrl: (String) -> Unit = {},
    onOpenLicenses: () -> Unit = {},
) {
    val scrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    // 视差进度逐帧变化：只以 State 传递，读取下沉到顶栏槽位与 graphicsLayer
    val scrollProgress = remember {
        derivedStateOf {
            when {
                lazyListState.firstVisibleItemIndex > 0 -> 1f
                else -> {
                    val spacer = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "logoSpacer" }
                    if (spacer != null && spacer.size > 0) {
                        (lazyListState.firstVisibleItemScrollOffset.toFloat() / spacer.size).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                }
            }
        }
    }

    val backdrop = rememberBlurBackdrop()
    val surfaceColor = colorScheme.surface
    val bandBrush = remember(surfaceColor) { GlassTopAppBarDefaults.bandBrush(surfaceColor) }

    Scaffold(
        topBar = {
            GlassTopAppBar(
                title = stringResource(R.string.about_title),
                expandable = false,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                progressiveBlur = backdrop != null,
                bandBrush = bandBrush,
                bandOverhang = GlassTopAppBarDefaults.BandOverhang,
                titleAlpha = { ((scrollProgress.value - 0.35f) / 0.65f).coerceIn(0f, 1f) },
                navigationIcon = {
                    val layoutDirection = LocalLayoutDirection.current
                    TooltipBox(text = stringResource(R.string.back)) {
                        GlassIconButton(
                            onClick = onBack,
                            modifier = Modifier.graphicsLayer {
                                scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                            },
                        ) {
                            Icon(
                                painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronBackward),
                                contentDescription = stringResource(R.string.back),
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets.systemBars
            .add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            AboutContent(
                updateViewModel = updateViewModel,
                innerPadding = innerPadding,
                scrollBehavior = scrollBehavior,
                lazyListState = lazyListState,
                scrollProgress = scrollProgress,
                onOpenUrl = onOpenUrl,
                onOpenLicenses = onOpenLicenses,
            )
        }
    }
}

@Composable
private fun AboutContent(
    updateViewModel: AppUpdateViewModel,
    innerPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    lazyListState: LazyListState,
    scrollProgress: State<Float>,
    onOpenUrl: (String) -> Unit,
    onOpenLicenses: () -> Unit,
) {
    val uiPlatform = koinInject<UiPlatform>()
    val isChecking by updateViewModel.isChecking.collectAsStateWithLifecycle()
    val alreadyLatestMsg = stringResource(R.string.already_latest_version)
    val checkFailedMsg = stringResource(R.string.check_update_failed)

    LaunchedEffect(updateViewModel, alreadyLatestMsg, checkFailedMsg) {
        updateViewModel.events.collect { event ->
            when (event) {
                is AppUpdateEvent.AlreadyLatest -> uiPlatform.showToast(alreadyLatestMsg)
                is AppUpdateEvent.CheckFailed -> uiPlatform.showToast(checkFailedMsg)
            }
        }
    }

    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current

    // 内容区至少铺满一屏（LazyColumn 视口高），内容更高时按内容增长——横屏矮视口下用固定高会把超出部分裁掉
    val viewportHeight by remember {
        derivedStateOf { lazyListState.layoutInfo.viewportSize.height }
    }

    // 图标/名称渐变始终启用（不跟随模糊开关），不支持 RuntimeShader 时回退到真实应用图标
    val backdrop = rememberBlurBackdrop(forceGradient = true)
    val context = LocalContext.current
    val appIcon = remember {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(context.packageName)
            val size = maxOf(drawable.intrinsicWidth, drawable.intrinsicHeight, 1)
            val bitmap = createBitmap(size, size)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(android.graphics.Canvas(bitmap))
            bitmap.asImageBitmap()
        }.getOrNull()
    }

    val isDark = isSystemInDarkTheme()
    val blurEnabled by rememberBlurEnabled()
    val effectBackground = remember { isRuntimeShaderSupported() }

    val cardBlendColors = remember(isDark) {
        if (isDark) ColorBlendToken.Overlay_Extra_Thin_Dark else ColorBlendToken.Pured_Regular_Light
    }
    val logoBlend = remember(isDark) {
        if (isDark) {
            listOf(
                BlendColorEntry(Color(0xe6a1a1a1.toInt()), BlurBlendMode.ColorDodge),
                BlendColorEntry(Color(0x4de6e6e6), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af500.toInt()), BlurBlendMode.Lab),
            )
        } else {
            listOf(
                BlendColorEntry(Color(0xcc4a4a4a.toInt()), BlurBlendMode.ColorBurn),
                BlendColorEntry(Color(0xff4f4f4f.toInt()), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af200.toInt()), BlurBlendMode.Lab),
            )
        }
    }

    var logoHeightDp by remember { mutableStateOf(300.dp) }

    fun versionCodeProgress() = ((scrollProgress.value - 0.05f) / 0.15f).coerceIn(0f, 1f)
    fun projectNameProgress() = ((scrollProgress.value - 0.20f) / 0.15f).coerceIn(0f, 1f)
    fun iconProgress() = ((scrollProgress.value - 0.35f) / 0.15f).coerceIn(0f, 1f)

    val scrollPadding = PaddingValues(
        top = innerPadding.calculateTopPadding(),
        start = innerPadding.calculateStartPadding(layoutDirection),
        end = innerPadding.calculateEndPadding(layoutDirection),
    )
    val logoPadding = PaddingValues(
        top = innerPadding.calculateTopPadding() + 40.dp,
        start = innerPadding.calculateStartPadding(layoutDirection),
        end = innerPadding.calculateEndPadding(layoutDirection),
    )

    BgEffectBackground(
        dynamicBackground = effectBackground,
        modifier = Modifier.fillMaxSize(),
        bgModifier = backdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier,
        effectBackground = effectBackground,
        alpha = { 1f - scrollProgress.value },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = logoPadding.calculateTopPadding() + 52.dp,
                    start = logoPadding.calculateStartPadding(layoutDirection),
                    end = logoPadding.calculateEndPadding(layoutDirection),
                )
                .onSizeChanged { size -> with(density) { logoHeightDp = size.height.toDp() } },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(88.dp)
                    .graphicsLayer {
                        alpha = 1 - iconProgress()
                        scaleX = 1 - iconProgress() * 0.05f
                        scaleY = 1 - iconProgress() * 0.05f
                    },
            ) {
                if (backdrop != null) {
                    // 仅用前景剪影，经 logoBlend 渐变着色后以 DstIn 裁出图标轮廓
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        modifier = Modifier
                            .requiredSize(160.dp)
                            .textureBlur(
                                backdrop = backdrop,
                                shape = RoundedCornerShape(20.dp),
                                blurRadius = BlurDefaults.MaxBlurRadius,
                                colors = BlurColors(blendColors = logoBlend),
                                contentBlendMode = BlendMode.DstIn,
                                enabled = true,
                            ),
                    )
                } else if (appIcon != null) {
                    Image(
                        bitmap = appIcon,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp),
                    )
                }
            }
            Text(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 5.dp)
                    .graphicsLayer {
                        alpha = 1 - projectNameProgress()
                        scaleX = 1 - projectNameProgress() * 0.05f
                        scaleY = 1 - projectNameProgress() * 0.05f
                    }
                    .then(
                        if (backdrop != null) {
                            Modifier.textureBlur(
                                backdrop = backdrop,
                                shape = RoundedCornerShape(16.dp),
                                blurRadius = 150f,
                                noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                colors = BlurColors(blendColors = logoBlend),
                                contentBlendMode = BlendMode.DstIn,
                                enabled = true,
                            )
                        } else Modifier
                    ),
                text = misc.VersionInfo.APP_NAME,
                color = colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                fontSize = 35.sp,
            )
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = 1 - versionCodeProgress()
                        scaleX = 1 - versionCodeProgress() * 0.05f
                        scaleY = 1 - versionCodeProgress() * 0.05f
                    },
                color = colorScheme.onSurfaceVariantSummary,
                text = "v${misc.VersionInfo.VERSION_NAME} (${misc.VersionInfo.VERSION_CODE})",
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
        }

        LazyColumn(
            state = lazyListState,
            modifier = Modifier
                .fillMaxSize()
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = scrollPadding.calculateTopPadding(),
                start = scrollPadding.calculateStartPadding(layoutDirection),
                end = scrollPadding.calculateEndPadding(layoutDirection),
            ),
        ) {
            item(key = "logoSpacer") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(logoHeightDp + 52.dp + logoPadding.calculateTopPadding() - scrollPadding.calculateTopPadding() + 126.dp),
                    contentAlignment = Alignment.TopCenter,
                    content = { },
                )
            }

            item(key = "about") {
                Column(modifier = Modifier.heightIn(min = with(density) { viewportHeight.toDp() }).padding(bottom = 12.dp)) {
                    val cardModifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .then(
                            if (backdrop != null) {
                                Modifier.textureBlur(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(CardCornerRadius),
                                    blurRadius = 60f,
                                    noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                    colors = BlurColors(blendColors = cardBlendColors),
                                    enabled = true,
                                )
                            } else Modifier
                        )
                    val cardColors = CardDefaults.defaultColors(
                        if (backdrop != null && blurEnabled) Color.Transparent else colorScheme.surfaceContainer,
                        Color.Transparent,
                    )
                    Card(modifier = cardModifier, cornerRadius = CardCornerRadius, colors = cardColors) {
                        ArrowPreference(
                            title = stringResource(R.string.check_for_updates),
                            summary = if (isChecking) {
                                stringResource(R.string.checking_for_updates)
                            } else {
                                stringResource(R.string.check_for_updates_summary)
                            },
                            onClick = {
                                if (!isChecking) {
                                    updateViewModel.checkForUpdate(misc.VersionInfo.VERSION_NAME, manual = true)
                                }
                            },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.about_view_source),
                            endActions = {
                                Text(
                                    text = stringResource(R.string.about_github),
                                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                                    color = colorScheme.onSurfaceVariantActions,
                                )
                            },
                            onClick = { onOpenUrl("https://github.com/Jursin/AppMarket") },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Card(modifier = cardModifier, cornerRadius = CardCornerRadius, colors = cardColors) {
                        ArrowPreference(
                            title = stringResource(R.string.about_license),
                            endActions = {
                                Text(
                                    text = stringResource(R.string.about_apache_license),
                                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                                    color = colorScheme.onSurfaceVariantActions,
                                )
                            },
                            onClick = {
                                onOpenUrl("https://www.apache.org/licenses/LICENSE-2.0.txt")
                            },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.about_open_source_licenses),
                            summary = stringResource(R.string.about_open_source_licenses_summary),
                            onClick = onOpenLicenses,
                        )
                    }

                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.systemBars))
                }
            }
        }
    }
}
