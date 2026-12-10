package ai.deepseek.dsh.mobile.ui.chat

import ai.deepseek.dsh.mobile.ChatUiState
import ai.deepseek.dsh.mobile.data.Role
import ai.deepseek.dsh.mobile.ui.theme.Dsh
import ai.deepseek.dsh.mobile.ui.theme.DshButton
import ai.deepseek.dsh.mobile.ui.theme.DshField
import ai.deepseek.dsh.mobile.ui.theme.css
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

class ChatActions(
    val onSend: (String) -> Unit,
    val onStop: () -> Unit,
    val onOpenSetup: () -> Unit,
)

@Composable
fun ChatScreen(state: ChatUiState, actions: ChatActions) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.text?.length) {
        if (state.messages.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(state.messages.lastIndex) }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Dsh.Bg)
            .imePadding(),
    ) {
        TopBar(state, actions)

        if (state.banner != null) {
            BasicText(
                text = state.banner,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Dsh.Surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                style = css(12.5f, Dsh.Danger, lineHeight = 1.4f),
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 14.dp),
        ) {
            items(state.messages) { message ->
                Bubble(
                    text = message.text,
                    isUser = message.role == Role.USER,
                    streaming = state.streaming && message == state.messages.lastOrNull(),
                )
            }
        }

        InputBar(
            value = input,
            onValueChange = { input = it },
            streaming = state.streaming,
            onSend = {
                val text = input.trim()
                if (text.isNotEmpty()) {
                    input = ""
                    actions.onSend(text)
                }
            },
            onStop = actions.onStop,
        )
    }
}

@Composable
private fun TopBar(state: ChatUiState, actions: ChatActions) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Dsh.Surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(
                state.title.ifBlank { "Chat" },
                style = css(15f, Dsh.Text, FontWeight.SemiBold, lineHeight = 1.3f),
            )
            BasicText(
                state.subtitle,
                modifier = Modifier.padding(top = 2.dp),
                style = css(11.5f, Dsh.Muted, lineHeight = 1.3f),
            )
        }
        BasicText(
            "Settings",
            modifier = Modifier
                .background(Dsh.Surface2, RoundedCornerShape(9.dp))
                .border(1.dp, Dsh.Line, RoundedCornerShape(9.dp))
                .clickable { actions.onOpenSetup() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            style = css(12.5f, Dsh.Muted, FontWeight.Medium),
        )
    }
}

@Composable
private fun Bubble(text: String, isUser: Boolean, streaming: Boolean) {
    val shape = RoundedCornerShape(
        topStart = 14.dp,
        topEnd = 14.dp,
        bottomStart = if (isUser) 14.dp else 4.dp,
        bottomEnd = if (isUser) 4.dp else 14.dp,
    )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Box(
            Modifier
                .widthIn(max = 320.dp)
                .background(if (isUser) Dsh.Accent else Dsh.Surface, shape)
                .border(1.dp, if (isUser) Dsh.Accent else Dsh.Line, shape)
                .padding(horizontal = 14.dp, vertical = 11.dp),
        ) {
            val shown = if (text.isEmpty() && streaming) "…" else text + if (streaming) " ▍" else ""
            BasicText(
                shown,
                style = css(15f, if (isUser) androidx.compose.ui.graphics.Color.White else Dsh.Text, lineHeight = 1.45f),
            )
        }
    }
}

@Composable
private fun InputBar(
    value: String,
    onValueChange: (String) -> Unit,
    streaming: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Dsh.Surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        DshField(
            value = value,
            onValueChange = onValueChange,
            placeholder = "Message…",
            singleLine = false,
            maxLines = 5,
            imeAction = ImeAction.Default,
        )
        if (streaming) {
            DshButton(
                text = "Stop",
                onClick = onStop,
                ghost = true,
                modifier = Modifier.padding(top = 10.dp),
            )
        } else {
            DshButton(
                text = "Send",
                onClick = onSend,
                enabled = value.isNotBlank(),
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}
