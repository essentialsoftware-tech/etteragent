package tech.essentialsoftware.etter.shared.weather.provider

import tech.essentialsoftware.etter.shared.weather.model.CityResult
import tech.essentialsoftware.etter.shared.weather.model.WeatherLocation
import tech.essentialsoftware.etter.shared.weather.model.WeatherSnapshot

interface WeatherProvider {
    val id: String
    val displayName: String
    val requiresApiKey: Boolean
    val signupUrl: String?
    val description: String

    suspend fun fetch(location: WeatherLocation, apiKey: String? = null): WeatherSnapshot

    suspend fun searchCities(query: String, apiKey: String? = null): List<CityResult>
}

class WeatherProviderException(
    val reason: Reason,
    message: String? = null,
) : Exception(message) {
    enum class Reason {
        BAD_RESPONSE,
        NETWORK,
        RATE_LIMITED,
        INVALID_API_KEY,
        MISSING_API_KEY,
    }
}
