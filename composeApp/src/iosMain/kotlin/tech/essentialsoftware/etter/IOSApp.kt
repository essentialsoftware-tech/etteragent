package tech.essentialsoftware.etter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import tech.essentialsoftware.etter.storage.IOSAgentStore

@Composable
fun IOSApp() {
    App(store = remember { IOSAgentStore() })
}
