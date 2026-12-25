package tech.essentialsoftware.etter.shared.agent

import io.ktor.client.HttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import tech.essentialsoftware.etter.shared.ai.AiCompletion
import tech.essentialsoftware.etter.shared.ai.AiCredentials
import tech.essentialsoftware.etter.shared.ai.AiException
import tech.essentialsoftware.etter.shared.ai.AiProviders
import tech.essentialsoftware.etter.shared.ai.AiClient
import tech.essentialsoftware.etter.shared.ai.AiTurn
import tech.essentialsoftware.etter.shared.ai.AgentPreferences
import tech.essentialsoftware.etter.shared.ai.ChatMessage
import tech.essentialsoftware.etter.shared.ai.ChatRole
import tech.essentialsoftware.etter.shared.ai.MemoryItem
import tech.essentialsoftware.etter.shared.ai.PersistentAgentData
import tech.essentialsoftware.etter.shared.weather.WeatherRepository
import tech.essentialsoftware.etter.shared.weather.model.WeatherLocation
import tech.essentialsoftware.etter.shared.weather.model.currentTimeMillis

class AgentRepository(
    private val store: AgentStore = InMemoryAgentStore(),
    private val aiClient: AiCompletion = AiClient(HttpClient()),
    weatherRepository: WeatherRepository = WeatherRepository(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val tools = listOf<AgentTool>(WeatherTool(weatherRepository)).associateBy { it.name }
    private val credentials = mutableMapOf<String, AiCredentials>()
    private var data = loadData()
    private var idCounter = data.messages.size.toLong() + data.memory.size

    private val _state = MutableStateFlow(data.toUiState())
    val state: StateFlow<AgentUiState> = _state.asStateFlow()

    suspend fun sendMessage(text: String) {
        val question = text.trim().take(MAX_MESSAGE_LENGTH)
        if (question.isEmpty() || _state.value.loading) return
        val userMessage = newMessage(question, ChatRole.USER)
        data = data.copy(messages = data.messages + userMessage)
        persist()
        _state.update {
            it.copy(messages = data.messages, loading = true, error = null)
        }
        try {
            val provider = AiProviders.byId(data.preferences.providerId)
            val savedCredentials = credentials[provider.id] ?: AiCredentials()
            val response = aiClient.complete(
                provider = provider,
                credentials = AiCredentials(
                    apiKey = savedCredentials.apiKey,
                    baseUrl = data.preferences.baseUrl.ifBlank { null } ?: savedCredentials.baseUrl,
                ),
                model = data.preferences.model.ifBlank { provider.defaultModel },
                system = buildSystemPrompt(),
                turns = data.messages.takeLast(MAX_TURNS).map { AiTurn(it.text, it.fromUser) },
            )
            val assistantMessage = newMessage(response, ChatRole.ASSISTANT)
            data = data.copy(messages = data.messages + assistantMessage)
            persist()
            _state.update {
                it.copy(messages = data.messages, loading = false, error = null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update {
                it.copy(loading = false, error = errorText(e))
            }
        }
    }

    fun updatePreferences(preferences: AgentPreferences) {
        data = data.copy(preferences = preferences)
        persist()
        _state.update {
            it.copy(preferences = preferences, error = null)
        }
    }

    fun setCredentials(providerId: String, apiKey: String, baseUrl: String? = null) {
        credentials[providerId] = AiCredentials(
            apiKey = apiKey.trim(),
            baseUrl = baseUrl?.trim()?.ifBlank { null },
        )
        _state.update { it.copy(error = null) }
    }

    fun addMemory(text: String) {
        val note = text.trim().take(MAX_MEMORY_LENGTH)
        if (note.isEmpty()) return
        val item = MemoryItem(
            id = nextId("memory"),
            text = note,
            createdAt = currentTimeMillis(),
        )
        data = data.copy(memory = data.memory + item)
        persist()
        _state.update { it.copy(memory = data.memory, error = null) }
    }

    fun removeMemory(id: String) {
        data = data.copy(memory = data.memory.filterNot { it.id == id })
        persist()
        _state.update { it.copy(memory = data.memory) }
    }

    fun clearMemory() {
        data = data.copy(memory = emptyList())
        persist()
        _state.update { it.copy(memory = emptyList()) }
    }

    fun clearConversation() {
        data = data.copy(messages = emptyList())
        persist()
        _state.update {
            it.copy(messages = emptyList(), loading = false, error = null)
        }
    }

    fun requestAction(toolName: String, arguments: Map<String, String>) {
        if (tools[toolName] == null) {
            _state.update { it.copy(error = "Unknown tool: $toolName") }
            return
        }
        val action = PendingAction(
            id = nextId("action"),
            toolName = toolName,
            arguments = arguments,
            createdAt = currentTimeMillis(),
        )
        _state.update {
            it.copy(pendingActions = it.pendingActions + action, error = null)
        }
    }

    fun requestWeatherAction(location: WeatherLocation) {
        requestAction(
            toolName = "weather",
            arguments = buildMap {
                put("latitude", location.latitude.toString())
                put("longitude", location.longitude.toString())
                location.name?.let { put("name", it) }
            },
        )
    }

    suspend fun approveAction(id: String) {
        if (_state.value.actionLoading) return
        val action = _state.value.pendingActions.firstOrNull { it.id == id } ?: return
        val tool = tools[action.toolName] ?: return
        _state.update {
            it.copy(
                pendingActions = it.pendingActions.filterNot { pending -> pending.id == id },
                actionLoading = true,
                error = null,
            )
        }
        try {
            val result = tool.execute(action.arguments)
            val message = newMessage(
                text = "Tool ${action.toolName} result:\n$result",
                role = ChatRole.ASSISTANT,
            )
            data = data.copy(messages = data.messages + message)
            persist()
            _state.update {
                it.copy(messages = data.messages, actionLoading = false, error = null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update {
                it.copy(actionLoading = false, error = errorText(e))
            }
        }
    }

    fun rejectAction(id: String) {
        _state.update {
            it.copy(pendingActions = it.pendingActions.filterNot { action -> action.id == id })
        }
    }

    fun toolDescriptions(): List<Pair<String, String>> = tools.values.map { it.name to it.description }

    private fun buildSystemPrompt(): String = buildString {
        append(data.preferences.instructions)
        if (data.memory.isNotEmpty()) {
            append("\n\nRemembered facts:\n")
            data.memory.forEach { append("- ${it.text}\n") }
        }
        if (tools.isNotEmpty()) {
            append("\n\nAvailable tools require explicit user approval before execution:\n")
            tools.values.forEach { append("- ${it.name}: ${it.description}\n") }
        }
        append("\nNever claim that a tool ran or that an action was completed without a successful result.")
    }

    private fun newMessage(text: String, role: ChatRole): ChatMessage = ChatMessage(
        id = nextId("message"),
        text = text,
        role = role,
        createdAt = currentTimeMillis(),
    )

    private fun nextId(prefix: String): String = "$prefix-${++idCounter}"

    private fun loadData(): PersistentAgentData {
        val raw = store.read(STORAGE_KEY) ?: return PersistentAgentData()
        return runCatching {
            json.decodeFromString(PersistentAgentData.serializer(), raw)
        }.getOrDefault(PersistentAgentData())
    }

    private fun persist() {
        store.write(STORAGE_KEY, json.encodeToString(PersistentAgentData.serializer(), data))
    }

    private fun PersistentAgentData.toUiState() = AgentUiState(
        preferences = preferences,
        messages = messages,
        memory = memory,
    )

    private fun errorText(error: Exception): String = when (error) {
        is AiException -> when (error.reason) {
            AiException.Reason.NOT_CONFIGURED -> "Configure an AI provider and API key in Settings."
            AiException.Reason.UNSUPPORTED -> "This AI provider is not available on this platform."
            AiException.Reason.INVALID_KEY -> "The AI provider rejected the API key."
            AiException.Reason.MODEL_NOT_FOUND -> "The selected model was not found."
            AiException.Reason.RATE_LIMITED -> "The AI provider rate limit was reached. Try again later."
            AiException.Reason.UNAVAILABLE -> "The AI provider is unavailable. Try again later."
            AiException.Reason.NETWORK -> "Could not reach the AI service."
            AiException.Reason.BAD_RESPONSE -> "The AI service returned an invalid response."
            AiException.Reason.TOOL_FAILED -> "The requested tool could not complete the action."
        }
        is IllegalArgumentException -> error.message ?: "Invalid tool arguments."
        else -> error.message ?: "Unexpected error."
    }

    private companion object {
        const val STORAGE_KEY = "etter.agent.v1"
        const val MAX_MESSAGE_LENGTH = 4000
        const val MAX_MEMORY_LENGTH = 1000
        const val MAX_TURNS = 20
    }
}
