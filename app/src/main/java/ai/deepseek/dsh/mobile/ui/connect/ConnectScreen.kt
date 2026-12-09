package ai.deepseek.dsh.mobile.ui.connect

import ai.deepseek.dsh.mobile.BuildConfig
import ai.deepseek.dsh.mobile.ConnectUiState
import ai.deepseek.dsh.mobile.R
import ai.deepseek.dsh.mobile.ui.theme.Dsh
import ai.deepseek.dsh.mobile.ui.theme.DshButton
import ai.deepseek.dsh.mobile.ui.theme.DshCard
import ai.deepseek.dsh.mobile.ui.theme.css
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class ConnectActions(
    val onInputChange: (String) -> Unit,
    val onConnect: () -> Unit,
    val onOpenSaved: () -> Unit,
    val onChangeHost: () -> Unit,
    val onOpenAnyway: () -> Unit,
)

/** `body { background: radial-gradient(1200px 600px at 50% -10%, rgba(77,107,254,.22), transparent 60%), var(--bg) }` */
private fun Modifier.dshBackground(): Modifier = this
    .background(Dsh.Bg)
    .drawBehind {
        val radius = 1200.dp.toPx()
        val center = Offset(size.width * 0.5f, size.height * -0.10f)
        // 1200 x 600 ellipse = circle squashed vertically by 0.5
        scale(scaleX = 1f, scaleY = 0.5f, pivot = center) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Dsh.Accent.copy(alpha = 0.22f),
                    0.6f to Dsh.Accent.copy(alpha = 0f),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }
    }

@Composable
fun ConnectScreen(state: ConnectUiState, actions: ConnectActions) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(state.focusToken) {
        if (state.focusToken > 0) runCatching { focusRequester.requestFocus() }
    }

    Box(
        Modifier
            .fillMaxSize()
            .dshBackground()
            // padding: calc(env(safe-area-inset-*) + 20px); adjustResize -> imePadding
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .imePadding()
            .padding(20.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // footer = 16px padding-top + 12px * 1.5 line
            val mainMinHeight = maxHeight - 34.dp
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // main { flex: 1; justify-content: center; max-width: 520px }
                Box(
                    Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .heightIn(min = mainMinHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(22.dp),
                    ) {
                        Brand()
                        if (state.showResume) {
                            ResumeCard(state, actions)
                        } else {
                            SetupCard(state, actions, focusRequester)
                        }
                        CommandHint()
                    }
                }
                BasicText(
                    text = "DSH mobile shell ${BuildConfig.VERSION_NAME}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    style = css(12f, Dsh.Muted).copy(textAlign = TextAlign.Center),
                )
            }
        }
    }
}

@Composable
private fun Brand() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(
            painter = painterResource(R.drawable.icon_192),
            contentDescription = null,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
        Column {
            BasicText("DeepSeek Harness", style = css(20f, Dsh.Text, FontWeight.Bold, letterSpacing = -0.2f))
            BasicText(
                "Mobile shell",
                modifier = Modifier.padding(top = 2.dp),
                style = css(13f, Dsh.Muted),
            )
        }
    }
}

@Composable
private fun SetupCard(state: ConnectUiState, actions: ConnectActions, focusRequester: FocusRequester) {
    DshCard {
        BasicText(
            "Harness address",
            modifier = Modifier.padding(bottom = 8.dp),
            style = css(13f, Dsh.Muted),
        )
        HostField(state.input, actions.onInputChange, actions.onConnect, focusRequester)
        DshButton(
            text = "Connect",
            onClick = actions.onConnect,
            enabled = !state.connecting,
            modifier = Modifier.padding(top = 12.dp),
        )
        BasicText(
            text = state.status,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 21.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = css(14f, if (state.statusIsError) Dsh.Danger else Dsh.Text),
        )
        if (state.failedUrl != null) {
            DshButton(
                text = "Open anyway",
                onClick = actions.onOpenAnyway,
                ghost = true,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun HostField(
    value: String,
    onValueChange: (String) -> Unit,
    onGo: () -> Unit,
    focusRequester: FocusRequester,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val mono = css(16f, Dsh.Text, family = FontFamily.Monospace)

    Box(
        Modifier
            .fillMaxWidth()
            // :focus { box-shadow: 0 0 0 3px rgba(77,107,254,.2) }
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
            .padding(15.dp), // 1px border + 14px padding
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = mono,
            cursorBrush = SolidColor(Dsh.Text),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(onGo = { onGo() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        BasicText("192.168.1.5:3080", style = mono.copy(color = Dsh.Placeholder))
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun ResumeCard(state: ConnectUiState, actions: ConnectActions) {
    DshCard {
        BasicText("Last connected to", style = css(13f, Dsh.Muted))
        BasicText(
            text = state.saved.orEmpty(),
            modifier = Modifier.padding(top = 6.dp, bottom = 14.dp),
            style = css(16f, Dsh.Text, family = FontFamily.Monospace),
        )
        // .row { display: flex; gap: 10px } .row > * { flex: 1 }; each button keeps margin-top: 12px
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DshButton(
                text = "Open",
                onClick = actions.onOpenSaved,
                modifier = Modifier.weight(1f).padding(top = 12.dp).fillMaxHeight(),
            )
            DshButton(
                text = "Change",
                onClick = actions.onChangeHost,
                ghost = true,
                modifier = Modifier.weight(1f).padding(top = 12.dp).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun CommandHint() {
    val shape = RoundedCornerShape(8.dp)
    Column(Modifier.fillMaxWidth()) {
        BasicText("Start the host on your computer first:", style = css(13f, Dsh.Muted))
        BasicText(
            text = "dsh --profile web --host <LAN-IP> --port 3080 --trusted-host <LAN-IP>:3080",
            modifier = Modifier
                .fillMaxWidth()
                .background(Dsh.Surface2, shape)
                .border(1.dp, Dsh.Line, shape)
                .padding(horizontal = 13.dp, vertical = 11.dp), // 1px border + 12/10px padding
            style = css(11.5f, Dsh.Muted, lineHeight = 1.6f, family = FontFamily.Monospace),
        )
    }
}
