package tech.essentialsoftware.etter.shared.agent

import tech.essentialsoftware.etter.shared.weather.WeatherRepository
import tech.essentialsoftware.etter.shared.weather.model.WeatherLocation

class WeatherTool(
    private val weatherRepository: WeatherRepository,
) : AgentTool {
    override val name = "weather"
    override val description = "Get current conditions and a short forecast for a geographic location."

    override suspend fun execute(arguments: Map<String, String>): String {
        val latitude = arguments["latitude"]?.toDoubleOrNull()
            ?: throw IllegalArgumentException("latitude is required")
        val longitude = arguments["longitude"]?.toDoubleOrNull()
            ?: throw IllegalArgumentException("longitude is required")
        val location = WeatherLocation(
            latitude = latitude,
            longitude = longitude,
            name = arguments["name"],
        )
        if (!weatherRepository.refresh(location, force = true)) {
            throw IllegalStateException("The weather provider could not fetch this location")
        }
        val snapshot = weatherRepository.state.value.snapshot
            ?: throw IllegalStateException("The weather provider returned no data")
        return buildString {
            append("${snapshot.locationName.ifBlank { "Unknown location" }}: ")
            append("${snapshot.tempC.toInt()}°C, ${snapshot.conditionText}, feels like ${snapshot.feelsLikeC.toInt()}°C. ")
            append("High ${snapshot.highC.toInt()}°, low ${snapshot.lowC.toInt()}°, rain chance ${snapshot.chanceOfRain ?: 0}%.")
            snapshot.hourly.take(6).forEach { hour ->
                append("\n${hour.timeMillis}: ${hour.tempC.toInt()}°C, ${hour.condition.name.lowercase()}, rain ${hour.chanceOfRain}%")
            }
        }
    }
}
