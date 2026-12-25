package tech.essentialsoftware.etter.shared.ai

data class AiProvider(
    val id: String,
    val displayName: String,
    val defaultModel: String,
    val defaultBaseUrl: String?,
    val signupUrl: String?,
    val needsBaseUrl: Boolean = false,
    val requiresApiKey: Boolean = true,
    val description: String = "",
) {
    val isOff: Boolean get() = id == AiProviders.OFF_ID
    val isOnDevice: Boolean get() = id == AiProviders.ON_DEVICE_ID
}

object AiProviders {
    const val OFF_ID = "off"
    const val ON_DEVICE_ID = "ondevice"

    val off = AiProvider(
        id = OFF_ID,
        displayName = "Not configured",
        defaultModel = "",
        defaultBaseUrl = null,
        signupUrl = null,
        requiresApiKey = false,
    )

    val onDevice = AiProvider(
        id = ON_DEVICE_ID,
        displayName = "On-device",
        defaultModel = "gemini-nano",
        defaultBaseUrl = null,
        signupUrl = null,
        requiresApiKey = false,
        description = "On-device execution is platform specific.",
    )

    val gemini = AiProvider(
        id = "gemini",
        displayName = "Gemini (AI Studio)",
        defaultModel = "gemini-3.5-flash-lite",
        defaultBaseUrl = null,
        signupUrl = "https://aistudio.google.com/apikey",
        description = "Google Gemini models.",
    )

    val openai = AiProvider(
        id = "openai",
        displayName = "OpenAI",
        defaultModel = "gpt-4o-mini",
        defaultBaseUrl = "https://api.openai.com/v1",
        signupUrl = "https://platform.openai.com/api-keys",
        needsBaseUrl = true,
        description = "OpenAI models or an OpenAI-compatible server.",
    )

    val openrouter = AiProvider(
        id = "openrouter",
        displayName = "OpenRouter",
        defaultModel = "google/gemini-2.5-flash-lite",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        signupUrl = "https://openrouter.ai/keys",
        needsBaseUrl = true,
        description = "Models from many providers behind one key.",
    )

    val mistral = AiProvider(
        id = "mistral",
        displayName = "Mistral AI",
        defaultModel = "mistral-small-latest",
        defaultBaseUrl = "https://api.mistral.ai/v1",
        signupUrl = "https://console.mistral.ai/",
        needsBaseUrl = true,
        description = "Mistral models through an OpenAI-compatible API.",
    )

    val all: List<AiProvider> = listOf(off, gemini, openai, openrouter, mistral)

    fun byId(id: String?): AiProvider = all.firstOrNull { it.id == id } ?: off
}
