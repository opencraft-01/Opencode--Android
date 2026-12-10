package ai.deepseek.dsh.mobile

import ai.deepseek.dsh.mobile.ui.chat.ChatActions
import ai.deepseek.dsh.mobile.ui.chat.ChatScreen
import ai.deepseek.dsh.mobile.ui.setup.SetupActions
import ai.deepseek.dsh.mobile.ui.setup.SetupScreen
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Capacitor: SplashScreen.launchShowDuration = 600 ms on #0B0E14
        val splash = installSplashScreen()
        var keepSplash = true
        splash.setKeepOnScreenCondition { keepSplash }
        lifecycleScope.launch {
            delay(600)
            keepSplash = false
        }

        super.onCreate(savedInstanceState)

        val bg = 0xFF0B0E14.toInt()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(bg),
            navigationBarStyle = SystemBarStyle.dark(bg),
        )
        setContent { DshApp() }
    }
}

@Composable
fun DshApp(vm: MainViewModel = viewModel()) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val setup by vm.setup.collectAsStateWithLifecycle()
    val chat by vm.chat.collectAsStateWithLifecycle()

    when (screen) {
        Screen.Setup -> SetupScreen(
            state = setup,
            actions = SetupActions(
                onProvider = vm::onProvider,
                onBaseUrl = vm::onBaseUrl,
                onApiKey = vm::onApiKey,
                onModel = vm::onModel,
                onFetchModels = vm::fetchModels,
                onPickModel = vm::onPickModel,
                onSave = vm::saveProfile,
                onUseProfile = vm::useProfile,
                onDeleteProfile = vm::deleteProfile,
                onSkip = vm::skip,
            ),
        )

        Screen.Chat -> ChatScreen(
            state = chat,
            actions = ChatActions(
                onSend = vm::send,
                onStop = vm::stop,
                onOpenSetup = vm::openSetup,
            ),
        )
    }
}
