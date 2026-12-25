package tech.essentialsoftware.etter.storage

import platform.Foundation.NSUserDefaults
import tech.essentialsoftware.etter.shared.agent.AgentStore

class IOSAgentStore : AgentStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun read(key: String): String? = defaults.stringForKey(key)

    override fun write(key: String, value: String) {
        defaults.setObject(value, forKey = key)
    }

    override fun delete(key: String) {
        defaults.removeObjectForKey(key)
    }
}
