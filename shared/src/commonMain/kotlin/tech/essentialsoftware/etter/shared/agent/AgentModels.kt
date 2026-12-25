package tech.essentialsoftware.etter.shared.agent

import tech.essentialsoftware.etter.shared.ai.AgentPreferences
import tech.essentialsoftware.etter.shared.ai.ChatMessage
import tech.essentialsoftware.etter.shared.ai.MemoryItem

data class PendingAction(
    val id: String,
    val toolName: String,
    val arguments: Map<String, String>,
    val createdAt: Long,
)

data class AgentUiState(
    val preferences: AgentPreferences = AgentPreferences(),
    val messages: List<ChatMessage> = emptyList(),
    val memory: List<MemoryItem> = emptyList(),
    val loading: Boolean = false,
    val actionLoading: Boolean = false,
    val error: String? = null,
    val pendingActions: List<PendingAction> = emptyList(),
)

interface AgentTool {
    val name: String
    val description: String

    suspend fun execute(arguments: Map<String, String>): String
}
