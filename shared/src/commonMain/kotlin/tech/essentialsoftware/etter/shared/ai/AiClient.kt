package tech.essentialsoftware.etter.shared.ai

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

class AiClient(
    private val httpClient: HttpClient,
) : AiCompletion {
    override suspend fun complete(
        provider: AiProvider,
        credentials: AiCredentials,
        model: String,
        system: String?,
        turns: List<AiTurn>,
        temperature: Double,
        maxTokens: Int,
    ): String {
        if (provider.isOff) throw AiException(AiException.Reason.NOT_CONFIGURED)
        if (provider.isOnDevice) throw AiException(AiException.Reason.UNSUPPORTED)
        if (provider.requiresApiKey && credentials.apiKey.isBlank()) {
            throw AiException(AiException.Reason.NOT_CONFIGURED, "Add an API key for ${provider.displayName}")
        }
        val selectedModel = model.ifBlank { provider.defaultModel }
        return when (provider.id) {
            AiProviders.gemini.id -> gemini(credentials.apiKey, selectedModel, system, turns, temperature)
            else -> openAiCompatible(
                baseUrl = credentials.baseUrl?.takeIf { it.isNotBlank() }
                    ?: provider.defaultBaseUrl
                    ?: throw AiException(AiException.Reason.NOT_CONFIGURED, "Add an API base URL"),
                apiKey = credentials.apiKey,
                model = selectedModel,
                system = system,
                turns = turns,
                temperature = temperature,
                maxTokens = maxTokens,
            )
        }
    }

    fun singlePrompt(system: String?, turns: List<AiTurn>): String {
        val conversation = turns.singleOrNull()?.text
            ?: (turns.joinToString("\n") { (if (it.fromUser) "User: " else "Assistant: ") + it.text } + "\nAssistant:")
        return listOfNotNull(system, conversation).joinToString("\n\n")
    }

    private suspend fun gemini(
        apiKey: String,
        model: String,
        system: String?,
        turns: List<AiTurn>,
        temperature: Double,
    ): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/${encodePathSegment(model)}:generateContent"
        val body = buildJsonObject {
            put("contents", buildJsonArray {
                turns.forEach { turn ->
                    add(buildJsonObject {
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", turn.text) })
                        })
                        put("role", if (turn.fromUser) "user" else "model")
                    })
                }
            })
            if (system != null) {
                put("systemInstruction", jsonContent(system))
            }
            put("generationConfig", buildJsonObject {
                put("temperature", temperature)
            })
        }
        val raw = post(url, body.toString(), mapOf("x-goog-api-key" to apiKey))
        val root = parse(raw)
        val text = root["candidates"]
            ?.asArray()
            ?.firstOrNull()
            ?.asObject()
            ?.get("content")
            ?.asObject()
            ?.get("parts")
            ?.asArray()
            ?.firstOrNull()
            ?.asObject()
            ?.get("text")
            ?.asText()
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        return text ?: throw AiException(AiException.Reason.BAD_RESPONSE)
    }

    private suspend fun openAiCompatible(
        baseUrl: String,
        apiKey: String,
        model: String,
        system: String?,
        turns: List<AiTurn>,
        temperature: Double,
        maxTokens: Int,
    ): String {
        val url = baseUrl.trimEnd('/') + "/chat/completions"
        val body = buildJsonObject {
            put("model", model)
            put("max_tokens", maxTokens)
            put("temperature", temperature)
            put("messages", buildJsonArray {
                if (system != null) {
                    add(buildJsonObject {
                        put("role", "system")
                        put("content", system)
                    })
                }
                turns.forEach { turn ->
                    add(buildJsonObject {
                        put("role", if (turn.fromUser) "user" else "assistant")
                        put("content", turn.text)
                    })
                }
            })
        }
        val raw = post(url, body.toString(), mapOf("Authorization" to "Bearer $apiKey"))
        val root = parse(raw)
        val text = root["choices"]
            ?.asArray()
            ?.firstOrNull()
            ?.asObject()
            ?.get("message")
            ?.asObject()
            ?.get("content")
            ?.asText()
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        return text ?: throw AiException(AiException.Reason.BAD_RESPONSE)
    }

    private fun encodePathSegment(value: String): String {
        val encoded = StringBuilder()
        value.encodeToByteArray().forEach { byte ->
            val b = byte.toInt() and 0xFF
            when (b) {
                in 'a'.code..'z'.code,
                in 'A'.code..'Z'.code,
                in '0'.code..'9'.code,
                '-'.code,
                '_'.code,
                '.'.code,
                '~'.code -> encoded.append(b.toChar())
                else -> {
                    encoded.append('%')
                    encoded.append(b.toString(16).uppercase().padStart(2, '0'))
                }
            }
        }
        return encoded.toString()
    }

    private fun jsonContent(text: String) = buildJsonObject {
        put("parts", buildJsonArray {
            add(buildJsonObject { put("text", text) })
        })
    }

    private fun parse(raw: String): JsonObject = try {
        Json.parseToJsonElement(raw).jsonObject
    } catch (e: Exception) {
        throw AiException(AiException.Reason.BAD_RESPONSE, e.message)
    }

    private suspend fun post(url: String, body: String, headers: Map<String, String>): String {
        val response = try {
            httpClient.post(url) {
                contentType(ContentType.Application.Json)
                headers.forEach { (name, value) -> header(name, value) }
                setBody(body)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            throw AiException(AiException.Reason.NETWORK, e.message)
        }
        val raw = response.bodyAsText()
        if (response.status.value in 200..299) return raw
        val errorMessage = runCatching {
            parse(raw)["error"]?.asObject()?.get("message")?.asText()
        }.getOrNull()
        val keyRejected = raw.contains("API_KEY_INVALID") || raw.contains("invalid_api_key")
        val reason = when {
            response.status.value == 401 || response.status.value == 403 || keyRejected -> AiException.Reason.INVALID_KEY
            response.status.value == 404 -> AiException.Reason.MODEL_NOT_FOUND
            response.status.value == 429 -> AiException.Reason.RATE_LIMITED
            response.status.value >= 500 -> AiException.Reason.UNAVAILABLE
            else -> AiException.Reason.BAD_RESPONSE
        }
        throw AiException(reason, errorMessage ?: "HTTP ${response.status.value}")
    }

    private fun JsonElement?.asObject(): JsonObject? = this as? JsonObject

    private fun JsonElement?.asArray(): JsonArray? = this as? JsonArray

    private fun JsonElement?.asText(): String? = (this as? JsonPrimitive)?.content
}
