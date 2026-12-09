package ai.deepseek.dsh.mobile.ui.theme

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** CSS custom properties from `www/index.html :root`. */
object Dsh {
    val Bg = Color(0xFF0B0E14)
    val Surface = Color(0xFF141A24)
    val Surface2 = Color(0xFF1B2431)
    val Line = Color(0xFF263143)
    val Text = Color(0xFFE9EEF7)
    val Muted = Color(0xFF93A1B8)
    val Accent = Color(0xFF4D6BFE)
    val AccentPress = Color(0xFF3F5AE0)
    val Danger = Color(0xFFFF6B6B)
    /** Chrome's default `::placeholder` colour. */
    val Placeholder = Color(0xFF757575)
}

/**
 * CSS-style text: unitless line-height multiplier with half-leading centred in the line box,
 * which is how the browser lays out `font: 16px/1.5 …`.
 */
fun css(
    size: Float,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    lineHeight: Float = 1.5f,
    family: FontFamily = FontFamily.Default,
    letterSpacing: Float? = null,
): TextStyle = TextStyle(
    fontSize = size.sp,
    lineHeight = (size * lineHeight).sp,
    fontWeight = weight,
    color = color,
    fontFamily = family,
    letterSpacing = if (letterSpacing != null) letterSpacing.sp else androidx.compose.ui.unit.TextUnit.Unspecified,
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
    ),
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

/** `.card` */
@Composable
fun DshCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .fillMaxWidth()
            .background(Dsh.Surface, shape)
            .border(1.dp, Dsh.Line, shape)
            .padding(19.dp), // 1px border + 18px padding
        content = content,
    )
}
