package ai.deepseek.dsh.mobile.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * `button` / `button.ghost` from the original CSS.
 *
 * - primary: accent fill, `:active` -> accent-press, white 600 text
 * - ghost: transparent, 1px line border, muted 500 text, `:active` -> surface-2
 * - disabled: opacity .6
 * - no ripple (the page sets `-webkit-tap-highlight-color: transparent`)
 *
 * The CSS gives every button `margin-top: 12px`; callers add that themselves.
 */
@Composable
fun DshButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ghost: Boolean = false,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(12.dp)
    val active = pressed && enabled
    val bg = if (ghost) {
        if (active) Dsh.Surface2 else Color.Transparent
    } else {
        if (active) Dsh.AccentPress else Dsh.Accent
    }

    Box(
        modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.6f)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bg)
            .then(if (ghost) Modifier.border(1.dp, Dsh.Line, shape) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = css(
                size = 16f,
                color = if (ghost) Dsh.Muted else Color.White,
                weight = if (ghost) FontWeight.Medium else FontWeight.SemiBold,
                lineHeight = 1.2f, // `line-height: normal`
            ),
        )
    }
}
