# DSH – Kotlin + Jetpack Compose

Native rewrite of the Capacitor shell from `dsh-mobile-app.zip`.

## What is in here

| Original (`apps/mobile`)                     | This project                                              |
| -------------------------------------------- | --------------------------------------------------------- |
| `www/index.html` connect screen (CSS + JS)   | `ui/connect/ConnectScreen.kt` (pixel values ported from the CSS) |
| `normalize()` JS                             | `data/HostAddress.kt` (+ unit tests)                      |
| `fetch(no-cors)` 4 s probe                   | `data/HostProbe.kt` (OkHttp, 4 s call timeout)            |
| `localStorage['dsh.mobile.host']`            | `data/HostStore.kt` (SharedPreferences)                   |
| Capacitor WebView -> `http://<host>:3080/`   | `ui/host/HostScreen.kt` (WebView in Compose)              |
| Splash 600 ms, `#0B0E14`                     | `installSplashScreen()` + 600 ms keep condition           |
| Back gesture walks WebView history           | `BackHandler` in `HostScreen`                             |
| `adjustResize`, cleartext HTTP, dark bars    | manifest + `imePadding()` + `enableEdgeToEdge`            |

Original launcher icons, app id (`ai.deepseek.dsh.mobile`) and version (`0.2.3-alpha.4`) are kept.

## Build

1. Open this folder in Android Studio (Ladybug+, JDK 17/21). Let Gradle sync (needs internet).
2. Run ▸ Run 'app', or `./gradlew assembleDebug`.
3. Start the host: `dsh --profile web --host <LAN-IP> --port 3080 --trusted-host <LAN-IP>:3080`.
4. Enter `<LAN-IP>:3080` in the app and tap Connect.

## Important: the chat UI is not in the zip

The zip only contains the connect screen. The chat UI, message-send animations, login/pairing and the
Host API (WebSocket + `/api` + cookies) are served by the Host itself and are not part of the archive.
`HostScreen` therefore loads that real UI in a WebView, so chat and its animations behave exactly like
the original app. To make the chat **native Compose** I need the web UI source
(`@deepseek-ai/dsh-client-ui-*`) or the WebSocket/API protocol, plus screenshots or a screen recording.

## Not compiled yet
Written without network access to Gradle, so it has not been built or run. If Android Studio reports
an error, send it and I will fix it.
