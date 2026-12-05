@file:Suppress("UNUSED", "UNUSED_PARAMETER", "UNUSED_RECEIVER", "UNUSED_PROPERTY", "UNUSED_VARIABLE", "SameParameterValue")
package top.app.market.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import top.app.market.R
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val ScaleInputTransformation = InputTransformation {
    if (!asCharSequence().all { it.isDigit() }) revertAllChanges()
}

@Composable
fun ScaleDialog(
    show: Boolean,
    backdrop: Backdrop?,
    onDismissRequest: () -> Unit,
    scaleProvider: () -> Float,
    onScaleChange: (Float) -> Unit,
) {
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.theme_page_scale),
        summary = stringResource(R.string.theme_page_scale_range),
        onDismissRequest = onDismissRequest,
    ) {
        val textState = rememberTextFieldState()
        LaunchedEffect(show) {
            if (show) textState.setTextAndPlaceCursorAtEnd((scaleProvider() * 100).toInt().toString())
        }
        GlassTextField(
            state = textState,
            modifier = Modifier.padding(bottom = 16.dp),
            lineLimits = TextFieldLineLimits.SingleLine,
            inputTransformation = ScaleInputTransformation,
            trailingIcon = {
                Text(
                    text = "%",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                )
            },
        )
        Row(horizontalArrangement = Arrangement.SpaceBetween) {
            GlassDialogButton(
                modifier = Modifier.weight(1f),
                onClick = onDismissRequest,
            ) {
                Text(text = stringResource(R.string.cancel), style = MiuixTheme.textStyles.button)
            }
            Spacer(Modifier.width(20.dp))
            GlassDialogButton(
                modifier = Modifier.weight(1f),
                role = GlassDialogButtonRole.Primary,
                onClick = {
                    val value = textState.text.toString().toIntOrNull()?.coerceIn(80, 110)
                        ?: (scaleProvider() * 100).toInt()
                    onScaleChange(value / 100f)
                    onDismissRequest()
                },
            ) {
                Text(text = stringResource(R.string.confirm), style = MiuixTheme.textStyles.button)
            }
        }
    }
}
