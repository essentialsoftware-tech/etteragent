package tech.essentialsoftware.etter.shared.agent

import kotlinx.coroutines.test.runTest
import tech.essentialsoftware.etter.shared.ai.AiCompletion
import tech.essentialsoftware.etter.shared.ai.AiCredentials
import tech.essentialsoftware.etter.shared.ai.AiProviders
import tech.essentialsoftware.etter.shared.ai.AiTurn
import tech.essentialsoftware.etter.shared.ai.AgentPreferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AgentRepositoryTest {
    @Test
    fun sendMessageAddsUserAndAssistantTurns() = runTest {
        val completion = RecordingCompletion()
        val repository = AgentRepository(
            store = InMemoryAgentStore(),
            aiClient = completion,
        )
        repository.updatePreferences(
            AgentPreferences(providerId = AiProviders.gemini.id, model = "test-model"),
        )
        repository.setCredentials(AiProviders.gemini.id, "test-key")

        repository.sendMessage("Hello")

        assertEquals(listOf("Hello", "Answer"), repository.state.value.messages.map { it.text })
        assertEquals("Hello", completion.turns.single().text)
        assertFalse(repository.state.value.loading)
    }

    @Test
    fun memorySurvivesRepositoryRecreation() {
        val store = InMemoryAgentStore()
        val first = AgentRepository(store = store, aiClient = RecordingCompletion())
        first.addMemory("Likes tea")

        val second = AgentRepository(store = store, aiClient = RecordingCompletion())

        assertEquals(listOf("Likes tea"), second.state.value.memory.map { it.text })
    }

    @Test
    fun toolActionWaitsForApproval() {
        val repository = AgentRepository(
            store = InMemoryAgentStore(),
            aiClient = RecordingCompletion(),
        )

        repository.requestAction("weather", mapOf("latitude" to "40.7", "longitude" to "-74.0"))

        assertEquals(1, repository.state.value.pendingActions.size)
        assertTrue(repository.state.value.messages.isEmpty())
        repository.rejectAction(repository.state.value.pendingActions.single().id)
        assertTrue(repository.state.value.pendingActions.isEmpty())
    }

    private class RecordingCompletion : AiCompletion {
        var turns: List<AiTurn> = emptyList()

        override suspend fun complete(
            provider: tech.essentialsoftware.etter.shared.ai.AiProvider,
            credentials: AiCredentials,
            model: String,
            system: String?,
            turns: List<AiTurn>,
            temperature: Double,
            maxTokens: Int,
        ): String {
            this.turns = turns
            return "Answer"
        }
    }
}
