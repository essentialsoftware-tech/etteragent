package tech.essentialsoftware.etter.shared.agent

interface AgentStore {
    fun read(key: String): String?

    fun write(key: String, value: String)

    fun delete(key: String)
}

class InMemoryAgentStore : AgentStore {
    private val values = mutableMapOf<String, String>()

    override fun read(key: String): String? = values[key]

    override fun write(key: String, value: String) {
        values[key] = value
    }

    override fun delete(key: String) {
        values.remove(key)
    }
}
