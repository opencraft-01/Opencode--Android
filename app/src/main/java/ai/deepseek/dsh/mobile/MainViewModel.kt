package ai.deepseek.dsh.mobile

import ai.deepseek.dsh.mobile.data.ApiProfile
import ai.deepseek.dsh.mobile.data.ApiProvider
import ai.deepseek.dsh.mobile.data.ChatApi
import ai.deepseek.dsh.mobile.data.ChatMessage
import ai.deepseek.dsh.mobile.data.ModelOption
import ai.deepseek.dsh.mobile.data.ProfileStore
import ai.deepseek.dsh.mobile.data.Role
import ai.deepseek.dsh.mobile.data.StreamEvent
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Setup : Screen
    data object Chat : Screen
}

/** State of the API setup screen. */
data class SetupUiState(
    val profiles: List<ApiProfile> = emptyList(),
    val selectedId: String? = null,
    val draft: ApiProfile = ApiProfile(),
    val models: List<ModelOption> = emptyList(),
    val fetchingModels: Boolean = false,
    val status: String = "",
    val statusIsError: Boolean = false,
)

/** State of the chat screen. */
data class ChatUiState(
    val title: String = "",
    val subtitle: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val streaming: Boolean = false,
    val banner: String? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = ProfileStore(app)
    private val api = ChatApi()
    private var streamJob: Job? = null

    private val _screen = MutableStateFlow<Screen>(Screen.Setup)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _setup = MutableStateFlow(SetupUiState())
    val setup: StateFlow<SetupUiState> = _setup.asStateFlow()

    private val _chat = MutableStateFlow(ChatUiState())
    val chat: StateFlow<ChatUiState> = _chat.asStateFlow()

    init {
        val profiles = store.load()
        val selected = profiles.firstOrNull { it.id == store.selectedId() } ?: profiles.firstOrNull()
        _setup.value = SetupUiState(
            profiles = profiles,
            selectedId = selected?.id,
            draft = selected ?: ApiProfile(),
        )
        _chat.value = chatStateFor(selected)
    }

    // ------------------------------------------------------------- setup

    fun onProvider(provider: ApiProvider) = _setup.update {
        it.copy(
            draft = it.draft.copy(
                provider = provider,
                baseUrl = provider.defaultBaseUrl,
                model = provider.defaultModel,
            ),
            models = emptyList(),
            status = "",
            statusIsError = false,
        )
    }

    fun onBaseUrl(value: String) = _setup.update {
        it.copy(draft = it.draft.copy(baseUrl = value), status = "", statusIsError = false)
    }

    fun onApiKey(value: String) = _setup.update {
        it.copy(draft = it.draft.copy(apiKey = value), status = "", statusIsError = false)
    }

    fun onModel(value: String) = _setup.update {
        it.copy(draft = it.draft.copy(model = value), status = "", statusIsError = false)
    }

    fun onPickModel(id: String) = _setup.update {
        it.copy(draft = it.draft.copy(model = id))
    }

    fun fetchModels() {
        val state = _setup.value
        if (state.fetchingModels) return
        if (state.draft.apiKey.isBlank()) {
            _setup.update { it.copy(status = "Add an API key first", statusIsError = true) }
            return
        }
        _setup.update { it.copy(fetchingModels = true, status = "Fetching models…", statusIsError = false) }
        viewModelScope.launch {
            val result = runCatching { api.fetchModels(state.draft) }
            _setup.update { current ->
                result.fold(
                    onSuccess = { models ->
                        current.copy(
                            fetchingModels = false,
                            models = models,
                            status = if (models.isEmpty()) "No models returned" else "${models.size} models",
                            statusIsError = models.isEmpty(),
                        )
                    },
                    onFailure = { error ->
                        current.copy(
                            fetchingModels = false,
                            status = error.message ?: "Could not fetch models",
                            statusIsError = true,
                        )
                    },
                )
            }
        }
    }

    fun saveProfile() {
        val draft = _setup.value.draft
        val problem = when {
            draft.baseUrl.isBlank() -> "Base URL is empty"
            draft.apiKey.isBlank() -> "API key is empty"
            draft.model.isBlank() -> "Pick or type a model"
            else -> null
        }
        if (problem != null) {
            _setup.update { it.copy(status = problem, statusIsError = true) }
            return
        }
        upsert(draft)
        openChat(draft)
    }

    fun useProfile(id: String) {
        val profile = _setup.value.profiles.firstOrNull { it.id == id } ?: return
        store.setSelected(profile.id)
        _setup.update { it.copy(selectedId = profile.id, draft = profile) }
        openChat(profile)
    }

    fun deleteProfile(id: String) {
        val remaining = _setup.value.profiles.filterNot { it.id == id }
        store.save(remaining)
        val selected = _setup.value.selectedId.takeIf { it != id }
        if (selected == null) store.setSelected(remaining.firstOrNull()?.id)
        _setup.update {
            it.copy(
                profiles = remaining,
                selectedId = if (it.selectedId == id) remaining.firstOrNull()?.id else it.selectedId,
                draft = if (it.draft.id == id) ApiProfile() else it.draft,
            )
        }
    }

    /** "Skip" on the setup screen: go straight to the chat with whatever is selected. */
    fun skip() {
        val profile = activeProfile()
        _screen.value = Screen.Chat
        _chat.value = chatStateFor(profile).copy(
            banner = if (profile == null) {
                "No provider configured yet. Open Settings and add a key to start chatting."
            } else {
                null
            },
        )
    }

    fun openSetup() {
        val profile = activeProfile()
        _setup.update {
            it.copy(
                profiles = store.load(),
                selectedId = profile?.id,
                draft = profile ?: it.draft,
            )
        }
        _screen.value = Screen.Setup
    }

    // ------------------------------------------------------------- chat

    fun send(text: String) {
        val profile = activeProfile()
        if (profile == null) {
            _chat.update {
                it.copy(banner = "No provider configured. Open Settings and add a key first.")
            }
            return
        }
        if (_chat.value.streaming) return

        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        _chat.update { state ->
            state.copy(
                banner = null,
                streaming = true,
                messages = state.messages +
                    ChatMessage(Role.USER, trimmed) +
                    ChatMessage(Role.ASSISTANT, ""),
            )
        }

        val history = _chat.value.messages.dropLast(1)
        streamJob = viewModelScope.launch {
            api.streamChat(profile, history).collect { event ->
                when (event) {
                    is StreamEvent.Delta -> appendToReply(event.text)
                    is StreamEvent.Failed -> appendToReply("\n\n⚠ ${event.message}")
                    StreamEvent.Done -> Unit
                }
            }
            _chat.update { it.copy(streaming = false) }
        }
    }

    fun stop() {
        streamJob?.cancel()
        streamJob = null
        _chat.update { it.copy(streaming = false) }
    }

    private fun appendToReply(text: String) = _chat.update { state ->
        val messages = state.messages.toMutableList()
        val last = messages.lastOrNull() ?: return@update state
        if (last.role != Role.ASSISTANT) return@update state
        messages[messages.lastIndex] = last.copy(text = last.text + text)
        state.copy(messages = messages)
    }

    // ------------------------------------------------------------- helpers

    private fun activeProfile(): ApiProfile? {
        val state = _setup.value
        return state.profiles.firstOrNull { it.id == state.selectedId } ?: state.profiles.firstOrNull()
    }

    private fun upsert(profile: ApiProfile) {
        val profiles = _setup.value.profiles.toMutableList()
        val index = profiles.indexOfFirst { it.id == profile.id }
        if (index >= 0) profiles[index] = profile else profiles.add(profile)
        store.save(profiles)
        store.setSelected(profile.id)
        _setup.update { it.copy(profiles = profiles, selectedId = profile.id, draft = profile) }
    }

    private fun openChat(profile: ApiProfile) {
        stop()
        _chat.value = chatStateFor(profile)
        _screen.value = Screen.Chat
    }

    private fun chatStateFor(profile: ApiProfile?): ChatUiState = ChatUiState(
        title = profile?.provider?.label ?: "No provider",
        subtitle = profile?.model?.ifBlank { "no model selected" } ?: "Add a provider in Settings",
        messages = emptyList(),
        streaming = false,
        banner = null,
    )
}
