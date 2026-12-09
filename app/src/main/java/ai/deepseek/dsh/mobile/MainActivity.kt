package ai.deepseek.dsh.mobile

import ai.deepseek.dsh.mobile.ui.connect.ConnectActions
import ai.deepseek.dsh.mobile.ui.connect.ConnectScreen
import ai.deepseek.dsh.mobile.ui.host.HostScreen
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
    val ui by vm.ui.collectAsStateWithLifecycle()

    when (val s = screen) {
        Screen.Connect -> ConnectScreen(
            state = ui,
            actions = ConnectActions(
                onInputChange = vm::onInputChange,
                onConnect = vm::connect,
                onOpenSaved = vm::openSaved,
                onChangeHost = vm::changeHost,
                onOpenAnyway = vm::openAnyway,
            ),
        )
        is Screen.Host -> HostScreen(url = s.url, onChangeHost = vm::backToConnect)
    }
}
