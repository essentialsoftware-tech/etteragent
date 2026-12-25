package tech.essentialsoftware.etter.shared.weather.model

import kotlinx.serialization.Serializable

@Serializable
enum class WeatherCondition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    HEAVY_RAIN,
    SLEET,
    SNOW,
    HAIL,
    THUNDERSTORM,
    UNKNOWN,
}

@Serializable
enum class AlertSeverity {
    MINOR,
    MODERATE,
    SEVERE,
    EXTREME,
    UNKNOWN,
    ;

    val isSevere: Boolean get() = this == SEVERE || this == EXTREME
}

@Serializable
data class WeatherLocation(
    val latitude: Double,
    val longitude: Double,
    val name: String? = null,
) {
    val query: String get() = "%.2f,%.2f".format(latitude, longitude)
}

@Serializable
data class CityResult(
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
) {
    val label: String get() = listOf(name, region, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
}

@Serializable
data class HourlyForecast(
    val timeMillis: Long,
    val tempC: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
    val chanceOfRain: Int,
    val precipitationMm: Double? = null,
    val snowfallCm: Double? = null,
    val feelsLikeC: Double? = null,
    val humidity: Int? = null,
    val windKph: Double? = null,
    val windGustKph: Double? = null,
    val windDirectionDeg: Double? = null,
    val uvIndex: Double? = null,
    val cloudCover: Int? = null,
    val cape: Double? = null,
    val lightningPotential: Double? = null,
)

@Serializable
data class DailyForecast(
    val dayMillis: Long,
    val highC: Double,
    val lowC: Double,
    val condition: WeatherCondition,
    val chanceOfRain: Int,
    val precipitationMm: Double? = null,
    val precipitationHours: Double? = null,
    val snowfallCm: Double? = null,
    val sunshineSeconds: Double? = null,
    val daylightSeconds: Double? = null,
    val windMaxKph: Double? = null,
    val windGustMaxKph: Double? = null,
    val windDirectionDeg: Double? = null,
    val uvIndex: Double? = null,
    val sunriseMillis: Long? = null,
    val sunsetMillis: Long? = null,
)

@Serializable
data class MinutelyPrecipitation(val timeMillis: Long, val mm: Double)

@Serializable
data class WeatherExtras(
    val pressureHpa: Double? = null,
    val visibilityKm: Double? = null,
    val dewPointC: Double? = null,
    val cloudCover: Int? = null,
    val uvIndex: Double? = null,
    val windGustKph: Double? = null,
    val windDirectionDeg: Double? = null,
    val precipitationMm: Double? = null,
    val sunriseMillis: Long? = null,
    val sunsetMillis: Long? = null,
    val moonPhase: Double? = null,
    val snowDepthCm: Double? = null,
    val freezingLevelM: Double? = null,
    val minutely: List<MinutelyPrecipitation>? = null,
)

@Serializable
data class WeatherAlert(
    val id: String,
    val event: String,
    val headline: String,
    val severity: AlertSeverity,
    val description: String,
    val effectiveMillis: Long?,
    val expiresMillis: Long?,
    val source: String? = null,
) {
    val isUrgent: Boolean
        get() = severity.isSevere

    fun isActive(now: Long): Boolean = expiresMillis == null || expiresMillis > now
}

@Serializable
data class WeatherSnapshot(
    val locationName: String,
    val region: String,
    val tempC: Double,
    val feelsLikeC: Double,
    val condition: WeatherCondition,
    val conditionText: String,
    val isDay: Boolean,
    val humidity: Int?,
    val windKph: Double,
    val chanceOfRain: Int?,
    val highC: Double,
    val lowC: Double,
    val hourly: List<HourlyForecast>,
    val alerts: List<WeatherAlert>,
    val updatedAt: Long,
    val providerId: String,
    val extras: WeatherExtras? = null,
    val daily: List<DailyForecast>? = null,
    val zoneId: String? = null,
) {
    fun activeAlerts(now: Long = currentTimeMillis()): List<WeatherAlert> = alerts.filter { it.isActive(now) }

    fun upcomingHours(now: Long = currentTimeMillis()): List<HourlyForecast> = hourly.filter { it.timeMillis + HOUR_MS > now }

    fun todayHighC(now: Long = currentTimeMillis()): Double = highC

    fun todayLowC(now: Long = currentTimeMillis()): Double = lowC

    fun upcomingDays(now: Long = currentTimeMillis()): List<DailyForecast> = daily.orEmpty().filter { it.dayMillis + DAY_MS > now }

    fun isDayAt(now: Long = currentTimeMillis()): Boolean = isDay
}

@Serializable
sealed interface WeatherError {
    @Serializable
    data object MissingApiKey : WeatherError
    @Serializable
    data object InvalidApiKey : WeatherError
    @Serializable
    data object NoLocation : WeatherError
    @Serializable
    data object LocationPermission : WeatherError
    @Serializable
    data object Network : WeatherError
    @Serializable
    data object RateLimited : WeatherError
    @Serializable
    data class Unknown(val message: String?) : WeatherError
}

@Serializable
data class WeatherState(
    val snapshot: WeatherSnapshot? = null,
    val loading: Boolean = false,
    val error: WeatherError? = null,
)

internal expect fun currentTimeMillis(): Long

private const val HOUR_MS = 60 * 60_000L
private const val DAY_MS = 24 * HOUR_MS
