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
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.resources.confirm
import top.app.market.resources.theme_page_scale
import top.app.market.resources.theme_page_scale_range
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
        title = stringResource(Res.string.theme_page_scale),
        summary = stringResource(Res.string.theme_page_scale_range),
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
                Text(text = stringResource(Res.string.cancel), style = MiuixTheme.textStyles.button)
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
                Text(text = stringResource(Res.string.confirm), style = MiuixTheme.textStyles.button)
            }
        }
    }
}
