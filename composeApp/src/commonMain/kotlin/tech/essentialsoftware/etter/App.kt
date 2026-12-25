package tech.essentialsoftware.etter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import tech.essentialsoftware.etter.shared.agent.AgentRepository
import tech.essentialsoftware.etter.shared.agent.AgentStore
import tech.essentialsoftware.etter.shared.agent.InMemoryAgentStore
import tech.essentialsoftware.etter.ui.screens.agent.AgentScreen
import tech.essentialsoftware.etter.ui.theme.EtterTheme

@Composable
fun App(
    store: AgentStore? = null,
) {
    EtterTheme {
        val agentStore = remember(store) { store ?: InMemoryAgentStore() }
        val repository = remember(agentStore) { AgentRepository(store = agentStore) }
        AgentScreen(repository = repository)
    }
}
