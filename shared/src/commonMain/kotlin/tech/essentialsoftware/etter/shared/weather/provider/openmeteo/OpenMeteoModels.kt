package tech.essentialsoftware.etter.shared.weather.provider.openmeteo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OpenMeteoResponse(
    val latitude: Double,
    val longitude: Double,
    val timezone: String? = null,
    val current: CurrentWeather? = null,
    val hourly: HourlyWeather? = null,
    val daily: DailyWeather? = null,
    @SerialName("minutely_15")
    val minutely15: MinutelyWeather? = null,
)

@Serializable
data class CurrentWeather(
    val time: Long? = null,
    @SerialName("temperature_2m")
    val temperature2m: Double? = null,
    @SerialName("relative_humidity_2m")
    val relativeHumidity2m: Int? = null,
    @SerialName("apparent_temperature")
    val apparentTemperature: Double? = null,
    @SerialName("is_day")
    val isDay: Int? = null,
    @SerialName("weather_code")
    val weatherCode: Int? = null,
    @SerialName("wind_speed_10m")
    val windSpeed10m: Double? = null,
    @SerialName("surface_pressure")
    val surfacePressure: Double? = null,
    @SerialName("wind_gusts_10m")
    val windGusts10m: Double? = null,
    @SerialName("wind_direction_10m")
    val windDirection10m: Double? = null,
    @SerialName("cloud_cover")
    val cloudCover: Int? = null,
    val precipitation: Double? = null,
    @SerialName("dew_point_2m")
    val dewPoint2m: Double? = null,
)

@Serializable
data class HourlyWeather(
    val time: List<Long>,
    @SerialName("temperature_2m")
    val temperature2m: List<Double?>? = null,
    @SerialName("precipitation_probability")
    val precipitationProbability: List<Int?>? = null,
    @SerialName("weather_code")
    val weatherCode: List<Int?>? = null,
    @SerialName("is_day")
    val isDay: List<Int?>? = null,
    val visibility: List<Double?>? = null,
    val precipitation: List<Double?>? = null,
    val snowfall: List<Double?>? = null,
    @SerialName("apparent_temperature")
    val apparentTemperature: List<Double?>? = null,
    @SerialName("relative_humidity_2m")
    val relativeHumidity2m: List<Int?>? = null,
    @SerialName("wind_speed_10m")
    val windSpeed10m: List<Double?>? = null,
    @SerialName("wind_gusts_10m")
    val windGusts10m: List<Double?>? = null,
    @SerialName("wind_direction_10m")
    val windDirection10m: List<Double?>? = null,
    @SerialName("uv_index")
    val uvIndex: List<Double?>? = null,
    @SerialName("cloud_cover")
    val cloudCover: List<Int?>? = null,
    val cape: List<Double?>? = null,
    @SerialName("lightning_potential")
    val lightningPotential: List<Double?>? = null,
    @SerialName("snow_depth")
    val snowDepth: List<Double?>? = null,
    @SerialName("freezing_level_height")
    val freezingLevelHeight: List<Double?>? = null,
)

@Serializable
data class DailyWeather(
    val time: List<Long>,
    @SerialName("temperature_2m_max")
    val temperature2mMax: List<Double?>? = null,
    @SerialName("temperature_2m_min")
    val temperature2mMin: List<Double?>? = null,
    @SerialName("precipitation_probability_max")
    val precipitationProbabilityMax: List<Int?>? = null,
    @SerialName("weather_code")
    val weatherCode: List<Int?>? = null,
    @SerialName("uv_index_max")
    val uvIndexMax: List<Double?>? = null,
    val sunrise: List<Long?>? = null,
    val sunset: List<Long?>? = null,
    @SerialName("moon_phase")
    val moonPhase: List<Double?>? = null,
    @SerialName("precipitation_sum")
    val precipitationSum: List<Double?>? = null,
    @SerialName("precipitation_hours")
    val precipitationHours: List<Double?>? = null,
    @SerialName("snowfall_sum")
    val snowfallSum: List<Double?>? = null,
    @SerialName("sunshine_duration")
    val sunshineDuration: List<Double?>? = null,
    @SerialName("daylight_duration")
    val daylightDuration: List<Double?>? = null,
    @SerialName("wind_speed_10m_max")
    val windSpeed10mMax: List<Double?>? = null,
    @SerialName("wind_gusts_10m_max")
    val windGusts10mMax: List<Double?>? = null,
    @SerialName("wind_direction_10m_dominant")
    val windDirection10mDominant: List<Double?>? = null,
)

@Serializable
data class MinutelyWeather(
    val time: List<Long>? = null,
    val precipitation: List<Double?>? = null,
)

@Serializable
data class GeocodingResponse(
    val results: List<GeocodingResult>? = null,
)

@Serializable
data class GeocodingResult(
    val name: String,
    val country: String? = null,
    val admin1: String? = null,
    val latitude: Double,
    val longitude: Double,
)
