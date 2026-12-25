package tech.essentialsoftware.etter.storage

import android.content.Context
import tech.essentialsoftware.etter.shared.agent.AgentStore

class AndroidAgentStore(context: Context) : AgentStore {
    private val preferences = context.applicationContext.getSharedPreferences("etter_agent", Context.MODE_PRIVATE)

    override fun read(key: String): String? = preferences.getString(key, null)

    override fun write(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }

    override fun delete(key: String) {
        preferences.edit().remove(key).apply()
    }
}
