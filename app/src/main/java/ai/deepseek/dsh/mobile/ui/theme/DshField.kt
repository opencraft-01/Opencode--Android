package ai.deepseek.dsh.mobile.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

/** Same look as the original `.field` from the connect page: surface-2 fill, 1px line, accent focus ring. */
@Composable
fun DshField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    password: Boolean = false,
    monospace: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val style = css(
        size = 16f,
        color = Dsh.Text,
        family = if (monospace) FontFamily.Monospace else FontFamily.Default,
    )

    Box(
        modifier
            .fillMaxWidth()
            .drawBehind {
                if (focused) {
                    val spread = 3.dp.toPx()
                    drawRoundRect(
                        color = Dsh.Accent.copy(alpha = 0.2f),
                        topLeft = Offset(-spread, -spread),
                        size = Size(size.width + spread * 2, size.height + spread * 2),
                        cornerRadius = CornerRadius(12.dp.toPx() + spread),
                    )
                }
            }
            .background(Dsh.Surface2, shape)
            .border(1.dp, if (focused) Dsh.Accent else Dsh.Line, shape)
            .padding(15.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            maxLines = maxLines,
            textStyle = style,
            cursorBrush = SolidColor(Dsh.Text),
            visualTransformation = if (password) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = keyboardType,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(
                onGo = { onImeAction?.invoke() },
                onDone = { onImeAction?.invoke() },
                onSend = { onImeAction?.invoke() },
                onNext = { onImeAction?.invoke() },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        BasicText(placeholder, style = style.copy(color = Dsh.Placeholder))
                    }
                    inner()
                }
            },
        )
    }
}

/** Small selectable pill, used for the provider picker and model list. */
@Composable
fun DshChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier
            .background(if (selected) Dsh.Accent else Dsh.Surface2, shape)
            .border(1.dp, if (selected) Dsh.Accent else Dsh.Line, shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        BasicText(
            text = text,
            style = css(
                size = 14f,
                color = if (selected) androidx.compose.ui.graphics.Color.White else Dsh.Muted,
                weight = androidx.compose.ui.text.font.FontWeight.Medium,
                lineHeight = 1.2f,
            ),
        )
    }
}
