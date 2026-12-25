package tech.essentialsoftware.etter

import androidx.compose.ui.window.ComposeWindow
import androidx.compose.ui.window.application

fun main() = application {
    ComposeWindow(onCloseRequest = ::exitApplication) {
        App()
    }
}
