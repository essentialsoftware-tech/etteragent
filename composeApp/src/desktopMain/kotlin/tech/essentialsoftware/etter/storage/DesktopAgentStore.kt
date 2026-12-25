package tech.essentialsoftware.etter.storage

import java.util.prefs.Preferences
import tech.essentialsoftware.etter.shared.agent.AgentStore

class DesktopAgentStore : AgentStore {
    private val preferences = Preferences.userRoot().node("/tech/essentialsoftware/etter")

    override fun read(key: String): String? = preferences.get(key, null)

    override fun write(key: String, value: String) {
        preferences.put(key, value)
    }

    override fun delete(key: String) {
        preferences.remove(key)
    }
}
