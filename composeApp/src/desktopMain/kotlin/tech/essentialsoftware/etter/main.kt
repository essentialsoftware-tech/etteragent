package tech.essentialsoftware.etter

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeWindow
import androidx.compose.ui.window.application
import tech.essentialsoftware.etter.storage.DesktopAgentStore

fun main() = application {
    ComposeWindow(onCloseRequest = ::exitApplication) {
        App(store = remember { DesktopAgentStore() })
    }
}
