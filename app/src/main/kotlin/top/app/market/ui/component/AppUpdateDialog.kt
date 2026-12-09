package top.app.market.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.app.market.R
import top.app.market.domain.model.update.AppReleaseInfo
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AppUpdateDialog(
    releaseInfo: AppReleaseInfo?,
    backdrop: Backdrop?,
    onDownload: (url: String) -> Unit,
    onDismiss: () -> Unit,
) {
    if (releaseInfo == null) return

    GlassDialog(
        show = true,
        backdrop = backdrop,
        title = stringResource(R.string.update_dialog_title, releaseInfo.versionName),
        onDismissRequest = onDismiss,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SelectionContainer(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = releaseInfo.releaseNotes.ifBlank { stringResource(R.string.update_default_release_notes) },
                    color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                )
            }

            GlassDialogButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onDownload(releaseInfo.mirrorDownloadUrl)
                    onDismiss()
                },
            ) {
                Text(
                    text = stringResource(R.string.update_download_mirror),
                    style = MiuixTheme.textStyles.button,
                )
            }

            GlassDialogButton(
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
                onClick = {
                    onDownload(releaseInfo.downloadUrl)
                    onDismiss()
                },
            ) {
                Text(
                    text = stringResource(R.string.update_download_official),
                    style = MiuixTheme.textStyles.button,
                )
            }

            GlassDialogButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = onDismiss,
            ) {
                Text(
                    text = stringResource(R.string.update_later),
                    style = MiuixTheme.textStyles.button,
                )
            }
        }
    }
}
