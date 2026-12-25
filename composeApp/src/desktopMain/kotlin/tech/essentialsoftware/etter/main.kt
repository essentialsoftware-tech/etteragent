package tech.essentialsoftware.etter

import androidx.compose.runtime.remember
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import tech.essentialsoftware.etter.storage.DesktopAgentStore

fun main() = application {
    Window(onCloseRequest = ::exitApplication) {
        App(store = remember { DesktopAgentStore() })
    }
}
