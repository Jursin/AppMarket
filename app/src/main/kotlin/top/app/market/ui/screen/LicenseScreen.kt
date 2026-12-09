package top.app.market.ui.screen

import android.annotation.SuppressLint
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.ui.compose.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.util.author
import top.app.market.R
import top.app.market.ui.component.AppTextButton
import top.app.market.ui.component.CardCornerRadius
import top.app.market.ui.component.LocalGlassBackdrop
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@SuppressLint("LocalContextResourcesRead")
@Composable
fun LicenseScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val backdrop = rememberBlurBackdrop()
    val dialogBackdrop = LocalGlassBackdrop.current
    val libs by produceLibraries {
        runCatching {
            context.assets.open("aboutlibraries.json").bufferedReader().use { it.readText() }
        }.getOrElse {
            context.resources.openRawResource(R.raw.aboutlibraries).bufferedReader().use { it.readText() }
        }
    }
    val libraries = remember(libs) {
        libs?.libraries?.sortedBy { it.name.lowercase() }.orEmpty()
    }
    var selectedLibrary by remember { mutableStateOf<Library?>(null) }

    MarketScaffold(
        title = stringResource(R.string.about_open_source_licenses),
        onBack = onBack,
        backdrop = backdrop,
    ) { innerPadding, backdropModifier, scrollBehavior ->
        Box(Modifier.fillMaxSize().then(backdropModifier)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                    bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
                ),
            ) {
                items(libraries, key = { it.uniqueId }) { library ->
                    LibraryCard(library = library, onClick = { selectedLibrary = library })
                }
            }
        }

        selectedLibrary?.let { library ->
            LicenseDialog(
                library = library,
                backdrop = dialogBackdrop,
                onDismiss = { selectedLibrary = null },
                onOpenUrl = { uriHandler.openUri(it) },
            )
        }
    }
}

@Composable
private fun LibraryCard(
    library: Library,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = CardCornerRadius,
        insideMargin = PaddingValues(16.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = library.name,
                style = MiuixTheme.textStyles.title2,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            library.artifactVersion?.let {
                Text(
                    text = it,
                    style = MiuixTheme.textStyles.title3,
                    color = MiuixTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = library.author,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(12.dp))
        library.licenses.forEach { license ->
            Card(
                cornerRadius = CardCornerRadius,
                colors = CardDefaults.defaultColors(
                    color = MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                    contentColor = MiuixTheme.colorScheme.onSurface,
                ),
            ) {
                Box(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text(
                        text = license.name,
                        color = MiuixTheme.colorScheme.primary,
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun LicenseDialog(
    library: Library,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop?,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    GlassDialog(
        show = true,
        backdrop = backdrop,
        title = library.name,
        summary = library.artifactVersion,
        summaryColor = MiuixTheme.colorScheme.primary,
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(library.licenses.toList()) { license ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = CardCornerRadius,
                        colors = CardDefaults.defaultColors(
                            color = MiuixTheme.colorScheme.surfaceContainerHighest,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = license.name,
                                style = MiuixTheme.textStyles.title3,
                                color = MiuixTheme.colorScheme.primary,
                                modifier = Modifier.clickable { license.url?.let(onOpenUrl) },
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = license.licenseContent ?: stringResource(R.string.license_no_text),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceContainer,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                library.website?.takeIf { it.isNotBlank() }?.let { website ->
                    AppTextButton(
                        text = stringResource(R.string.license_visit_website),
                        onClick = { onOpenUrl(website) },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                }
                AppTextButton(
                    text = stringResource(R.string.license_close),
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
