package ai.deepseek.dsh.mobile

import ai.deepseek.dsh.mobile.data.HostAddress
import ai.deepseek.dsh.mobile.data.HostProbe
import ai.deepseek.dsh.mobile.data.HostStore
import ai.deepseek.dsh.mobile.data.HostUrl
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Connect : Screen
    data class Host(val url: String) : Screen
}

/** State of the connect screen (maps 1:1 to the DOM state of the original page). */
data class ConnectUiState(
    /** Value stored under `dsh.mobile.host`, if any. */
    val saved: String? = null,
    /** `true` = "Last connected to" card, `false` = setup card. */
    val showResume: Boolean = false,
    val input: String = "",
    val status: String = "",
    val statusIsError: Boolean = false,
    val connecting: Boolean = false,
    /** Non-null once a probe failed: drives the "Open anyway" button. */
    val failedUrl: HostUrl? = null,
    /** Incremented to ask the text field for focus (the "Change" button). */
    val focusToken: Int = 0,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = HostStore(app)
    private val probe = HostProbe()

    private val _screen = MutableStateFlow<Screen>(Screen.Connect)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _ui = MutableStateFlow(initialState(reset = false))
    val ui: StateFlow<ConnectUiState> = _ui.asStateFlow()

    private fun initialState(reset: Boolean): ConnectUiState {
        val saved = store.read()
        return if (saved != null && !reset) {
            ConnectUiState(saved = saved, showResume = true)
        } else {
            if (reset) store.clear()
            ConnectUiState(saved = saved, showResume = false, input = saved.stripScheme())
        }
    }

    fun onInputChange(value: String) = _ui.update { it.copy(input = value) }

    fun connect() {
        val current = _ui.value
        if (current.connecting) return
        val url = HostAddress.normalize(current.input)
        if (url == null) {
            _ui.update {
                it.copy(status = "Enter an address like 192.168.1.5:3080", statusIsError = true)
            }
            return
        }
        _ui.update { it.copy(connecting = true, status = "Checking ${url.host}…", statusIsError = false) }
        viewModelScope.launch {
            val ok = probe.reachable(url.href)
            _ui.update { it.copy(connecting = false) }
            if (ok) {
                _ui.update { it.copy(status = "Opening…", statusIsError = false) }
                go(url)
            } else {
                _ui.update {
                    it.copy(
                        status = "Could not reach ${url.host}. Same Wi-Fi? Host running?",
                        statusIsError = true,
                        failedUrl = url,
                    )
                }
            }
        }
    }

    fun openSaved() {
        val url = HostAddress.normalize(_ui.value.saved)
        if (url != null) {
            go(url)
        } else {
            store.clear()
            _ui.update { it.copy(showResume = false) }
        }
    }

    fun changeHost() {
        val saved = _ui.value.saved
        store.clear()
        _ui.update {
            it.copy(showResume = false, input = saved.stripScheme(), focusToken = it.focusToken + 1)
        }
    }

    fun openAnyway() {
        _ui.value.failedUrl?.let(::go)
    }

    /** Equivalent of loading `index.html?reset`: forget the host, prefill the old one, no auto-resume. */
    fun backToConnect() {
        _ui.value = initialState(reset = true)
        _screen.value = Screen.Connect
    }

    private fun go(url: HostUrl) {
        store.write(url.href)
        _screen.value = Screen.Host(url.href)
    }

    private fun String?.stripScheme(): String =
        this?.replace(Regex("^https?://"), "")?.removeSuffix("/").orEmpty()
}
