package tech.essentialsoftware.etter.shared.ai

import kotlinx.serialization.Serializable

@Serializable
data class AiTurn(
    val text: String,
    val fromUser: Boolean,
)

@Serializable
enum class ChatRole {
    USER,
    ASSISTANT,
}

@Serializable
data class ChatMessage(
    val id: String,
    val text: String,
    val role: ChatRole,
    val createdAt: Long,
) {
    val fromUser: Boolean get() = role == ChatRole.USER
}

@Serializable
data class MemoryItem(
    val id: String,
    val text: String,
    val createdAt: Long,
)

const val DEFAULT_AGENT_INSTRUCTIONS: String =
    "You are Etter, a helpful personal AI agent. Answer clearly and concisely. " +
        "Ask for clarification when a request is ambiguous. Do not claim to have taken an action unless it was completed."

@Serializable
data class AgentPreferences(
    val providerId: String = AiProviders.OFF_ID,
    val model: String = "",
    val baseUrl: String = "",
    val agentName: String = "Etter",
    val instructions: String = DEFAULT_AGENT_INSTRUCTIONS,
)

@Serializable
data class PersistentAgentData(
    val preferences: AgentPreferences = AgentPreferences(),
    val messages: List<ChatMessage> = emptyList(),
    val memory: List<MemoryItem> = emptyList(),
)

data class AiCredentials(
    val apiKey: String = "",
    val baseUrl: String? = null,
)

interface AiCompletion {
    suspend fun complete(
        provider: AiProvider,
        credentials: AiCredentials,
        model: String,
        system: String?,
        turns: List<AiTurn>,
        temperature: Double = 0.6,
        maxTokens: Int = 1024,
    ): String
}

class AiException(
    val reason: Reason,
    message: String? = null,
) : Exception(message) {
    enum class Reason {
        NOT_CONFIGURED,
        UNSUPPORTED,
        INVALID_KEY,
        MODEL_NOT_FOUND,
        RATE_LIMITED,
        UNAVAILABLE,
        NETWORK,
        BAD_RESPONSE,
        TOOL_FAILED,
    }
}
