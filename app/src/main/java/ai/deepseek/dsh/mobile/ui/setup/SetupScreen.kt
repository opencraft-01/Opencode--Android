package ai.deepseek.dsh.mobile.ui.setup

import ai.deepseek.dsh.mobile.SetupUiState
import ai.deepseek.dsh.mobile.data.ApiProvider
import ai.deepseek.dsh.mobile.ui.theme.Dsh
import ai.deepseek.dsh.mobile.ui.theme.DshButton
import ai.deepseek.dsh.mobile.ui.theme.DshCard
import ai.deepseek.dsh.mobile.ui.theme.DshChip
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class SetupActions(
    val onProvider: (ApiProvider) -> Unit,
    val onBaseUrl: (String) -> Unit,
    val onApiKey: (String) -> Unit,
    val onModel: (String) -> Unit,
    val onFetchModels: () -> Unit,
    val onPickModel: (String) -> Unit,
    val onSave: () -> Unit,
    val onUseProfile: (String) -> Unit,
    val onDeleteProfile: (String) -> Unit,
    val onSkip: () -> Unit,
)

@Composable
fun SetupScreen(state: SetupUiState, actions: SetupActions) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Dsh.Bg)
            .imePadding()
            .padding(20.dp),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Header()
                    ProfileCard(state, actions)
                    EditCard(state, actions)
                    Footer(actions)
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Column {
        BasicText("API setup", style = css(22f, Dsh.Text, FontWeight.Bold, letterSpacing = -0.2f))
        BasicText(
            "Bring your own key — Gemini, Claude, or any OpenAI-compatible endpoint.",
            modifier = Modifier.padding(top = 4.dp),
            style = css(13.5f, Dsh.Muted),
        )
    }
}

@Composable
private fun ProfileCard(state: SetupUiState, actions: SetupActions) {
    if (state.profiles.isEmpty()) return
    DshCard {
        BasicText("Saved providers", style = css(13f, Dsh.Muted))
        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.profiles.forEach { profile ->
                val active = profile.id == state.selectedId
                val shape = RoundedCornerShape(12.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(if (active) Dsh.Surface2 else Dsh.Surface, shape)
                        .border(1.dp, if (active) Dsh.Accent else Dsh.Line, shape)
                        .clickable { actions.onUseProfile(profile.id) }
                        .padding(horizontal = 13.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        BasicText(
                            profile.title,
                            style = css(14.5f, Dsh.Text, FontWeight.Medium, lineHeight = 1.3f),
                        )
                        BasicText(
                            profile.baseUrl,
                            modifier = Modifier.padding(top = 2.dp),
                            style = css(11.5f, Dsh.Muted, lineHeight = 1.3f),
                        )
                    }
                    BasicText(
                        "✕",
                        modifier = Modifier
                            .clickable { actions.onDeleteProfile(profile.id) }
                            .padding(start = 14.dp, top = 2.dp, bottom = 2.dp),
                        style = css(15f, Dsh.Muted),
                    )
                }
            }
        }
    }
}

@Composable
private fun EditCard(state: SetupUiState, actions: SetupActions) {
    DshCard {
        BasicText("Provider", style = css(13f, Dsh.Muted))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ApiProvider.entries.forEach { provider ->
                DshChip(
                    text = provider.short,
                    selected = state.draft.provider == provider,
                    onClick = { actions.onProvider(provider) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        BasicText(
            "Base URL",
            modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
            style = css(13f, Dsh.Muted),
        )
        DshField(
            value = state.draft.baseUrl,
            onValueChange = actions.onBaseUrl,
            placeholder = state.draft.provider.defaultBaseUrl,
            monospace = true,
            keyboardType = KeyboardType.Uri,
        )

        BasicText(
            "API key",
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
            style = css(13f, Dsh.Muted),
        )
        DshField(
            value = state.draft.apiKey,
            onValueChange = actions.onApiKey,
            placeholder = "sk-… / AIza…",
            password = true,
            monospace = true,
        )

        BasicText(
            "Model",
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
            style = css(13f, Dsh.Muted),
        )
        DshField(
            value = state.draft.model,
            onValueChange = actions.onModel,
            placeholder = state.draft.provider.defaultModel,
            monospace = true,
        )

        DshButton(
            text = if (state.fetchingModels) "Fetching models…" else "Fetch models",
            onClick = actions.onFetchModels,
            ghost = true,
            enabled = !state.fetchingModels,
            modifier = Modifier.padding(top = 12.dp),
        )

        if (state.models.isNotEmpty()) {
            BasicText(
                "${state.models.size} models · free first",
                modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
                style = css(12f, Dsh.Muted),
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.models.take(80).forEach { model ->
                    val selected = model.id == state.draft.model
                    val shape = RoundedCornerShape(9.dp)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(if (selected) Dsh.Surface2 else Dsh.Surface, shape)
                            .border(1.dp, if (selected) Dsh.Accent else Dsh.Line, shape)
                            .clickable { actions.onPickModel(model.id) }
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                    ) {
                        BasicText(
                            model.label,
                            style = css(
                                12.5f,
                                if (model.free) Dsh.Text else Dsh.Muted,
                                family = androidx.compose.ui.text.font.FontFamily.Monospace,
                                lineHeight = 1.3f,
                            ),
                        )
                    }
                }
            }
        }

        BasicText(
            text = state.status,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .heightIn(min = 20.dp),
            style = css(13.5f, if (state.statusIsError) Dsh.Danger else Dsh.Muted),
        )

        DshButton(
            text = "Save and start chatting",
            onClick = actions.onSave,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun Footer(actions: SetupActions) {
    Column(Modifier.fillMaxWidth()) {
        DshButton(
            text = "Skip",
            onClick = actions.onSkip,
            ghost = true,
            modifier = Modifier.padding(top = 12.dp),
        )
        BasicText(
            text = "Skip opens the chat with the currently selected provider.",
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            style = css(12f, Dsh.Muted).copy(textAlign = TextAlign.Center),
        )
    }
}
