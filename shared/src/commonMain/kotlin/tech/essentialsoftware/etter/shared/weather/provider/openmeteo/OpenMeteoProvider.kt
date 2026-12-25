package tech.essentialsoftware.etter.shared.weather.provider.openmeteo

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import tech.essentialsoftware.etter.shared.weather.model.CityResult
import tech.essentialsoftware.etter.shared.weather.model.DailyForecast
import tech.essentialsoftware.etter.shared.weather.model.HourlyForecast
import tech.essentialsoftware.etter.shared.weather.model.MinutelyPrecipitation
import tech.essentialsoftware.etter.shared.weather.model.WeatherCondition
import tech.essentialsoftware.etter.shared.weather.model.WeatherExtras
import tech.essentialsoftware.etter.shared.weather.model.WeatherLocation
import tech.essentialsoftware.etter.shared.weather.model.WeatherSnapshot
import tech.essentialsoftware.etter.shared.weather.model.currentTimeMillis
import tech.essentialsoftware.etter.shared.weather.provider.WeatherProvider
import tech.essentialsoftware.etter.shared.weather.provider.WeatherProviderException
import tech.essentialsoftware.etter.shared.weather.provider.WeatherStrings

object OpenMeteoModels {
    data class Model(val id: String?, val label: String)

    val all = listOf(
        Model(null, "Auto (best match)"),
        Model("ecmwf_ifs", "ECMWF IFS HRES 0.1°"),
        Model("ecmwf_ifs025", "ECMWF IFS 0.25°"),
        Model("gfs_seamless", "NOAA GFS / HRRR"),
        Model("icon_seamless", "DWD ICON"),
        Model("meteofrance_seamless", "Météo-France"),
        Model("ukmo_seamless", "UK Met Office"),
        Model("gem_seamless", "Environment Canada GEM"),
        Model("jma_seamless", "JMA"),
    )

    fun label(id: String?): String = all.firstOrNull { it.id == id }?.label ?: all.first().label
}

class OpenMeteoProvider(
    private val httpClient: HttpClient,
    private val strings: WeatherStrings,
    private val selectedModel: () -> String? = { null },
) : WeatherProvider {

    override val id = "openmeteo"
    override val displayName = "Open-Meteo"
    override val requiresApiKey = false
    override val signupUrl: String? = null
    override val description = "Default forecast source. No API key required."

    override suspend fun fetch(location: WeatherLocation, apiKey: String?): WeatherSnapshot =
        fetchModel(location, selectedModel())

    internal suspend fun fetchModel(location: WeatherLocation, model: String?): WeatherSnapshot {
        val response: OpenMeteoResponse = try {
            httpClient.get("https://api.open-meteo.com/v1/forecast") {
                parameter("latitude", location.latitude)
                parameter("longitude", location.longitude)
                parameter("current", "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m,surface_pressure,wind_gusts_10m,wind_direction_10m,cloud_cover,precipitation,dew_point_2m")
                parameter("hourly", "temperature_2m,precipitation_probability,weather_code,is_day,visibility,precipitation,snowfall,apparent_temperature,relative_humidity_2m,wind_speed_10m,wind_gusts_10m,wind_direction_10m,uv_index,cloud_cover,cape,lightning_potential,snow_depth,freezing_level_height")
                parameter("daily", "temperature_2m_max,temperature_2m_min,precipitation_probability_max,weather_code,uv_index_max,sunrise,sunset,moon_phase,precipitation_sum,precipitation_hours,snowfall_sum,sunshine_duration,daylight_duration,wind_speed_10m_max,wind_gusts_10m_max,wind_direction_10m_dominant")
                parameter("minutely_15", "precipitation")
                parameter("forecast_minutely_15", 24)
                parameter("forecast_days", 7)
                parameter("timezone", "auto")
                parameter("wind_speed_unit", "kmh")
                parameter("timeformat", "unixtime")
                model?.let { parameter("models", it) }
            }.body()
        } catch (e: Exception) {
            throw WeatherProviderException(WeatherProviderException.Reason.NETWORK, e.message)
        }

        val place = location.name?.let { it to "" } ?: reverseGeocode(location.latitude, location.longitude)
        return parse(response, place)
    }

    override suspend fun searchCities(query: String, apiKey: String?): List<CityResult> {
        val response: GeocodingResponse = try {
            httpClient.get("https://geocoding-api.open-meteo.com/v1/search") {
                parameter("name", query)
                parameter("count", 10)
                parameter("language", "en")
                parameter("format", "json")
            }.body()
        } catch (e: Exception) {
            throw WeatherProviderException(WeatherProviderException.Reason.NETWORK, e.message)
        }
        return response.results.orEmpty().map {
            CityResult(
                name = it.name,
                region = it.admin1.orEmpty(),
                country = it.country.orEmpty(),
                latitude = it.latitude,
                longitude = it.longitude,
            )
        }
    }

    private suspend fun reverseGeocode(lat: Double, lon: Double): Pair<String, String>? {
        return try {
            val response: GeocodingResponse = httpClient.get("https://geocoding-api.open-meteo.com/v1/search") {
                parameter("latitude", lat)
                parameter("longitude", lon)
                parameter("count", 1)
            }.body()
            response.results?.firstOrNull()?.let { it.name to (it.admin1 ?: "") }
        } catch (_: Exception) {
            null
        }
    }

    private fun parse(json: OpenMeteoResponse, place: Pair<String, String>?): WeatherSnapshot {
        val now = currentTimeMillis()
        val current = json.current ?: throw WeatherProviderException(WeatherProviderException.Reason.BAD_RESPONSE)
        val hourly = json.hourly ?: throw WeatherProviderException(WeatherProviderException.Reason.BAD_RESPONSE)
        val daily = json.daily ?: throw WeatherProviderException(WeatherProviderException.Reason.BAD_RESPONSE)

        val times = hourly.time
        val temps = hourly.temperature2m
        val codes = hourly.weatherCode
        val day = hourly.isDay
        val rain = hourly.precipitationProbability

        fun listAt(list: List<*>?, i: Int): Double? = (list?.getOrNull(i) as? Number)?.toDouble()

        val hourlyList = buildList {
            for (i in times.indices) {
                val time = times[i] * 1000L
                val temp = temps?.getOrNull(i) ?: continue
                if (time + HOUR_MS <= now) continue
                add(
                    HourlyForecast(
                        timeMillis = time,
                        tempC = temp,
                        condition = conditionFor(codes?.getOrNull(i) ?: -1),
                        isDay = day?.getOrNull(i) != 0,
                        chanceOfRain = rain?.getOrNull(i) ?: 0,
                        precipitationMm = listAt(hourly.precipitation, i),
                        snowfallCm = listAt(hourly.snowfall, i),
                        feelsLikeC = listAt(hourly.apparentTemperature, i),
                        humidity = listAt(hourly.relativeHumidity2m, i)?.toInt(),
                        windKph = listAt(hourly.windSpeed10m, i),
                        windGustKph = listAt(hourly.windGusts10m, i),
                        windDirectionDeg = listAt(hourly.windDirection10m, i),
                        uvIndex = listAt(hourly.uvIndex, i),
                        cloudCover = listAt(hourly.cloudCover, i)?.toInt(),
                        cape = listAt(hourly.cape, i),
                        lightningPotential = listAt(hourly.lightningPotential, i),
                    ),
                )
            }
        }.take(MAX_FORECAST_HOURS)

        val code = current.weatherCode ?: -1
        val temp = current.temperature2m ?: 0.0
        val currentHourIndex = times.indices.firstOrNull { times[it] * 1000L + HOUR_MS > now } ?: 0

        val dayTimes = daily.time
        val dailyCodes = daily.weatherCode
        val dailyRain = daily.precipitationProbabilityMax
        val dailyHigh = daily.temperature2mMax
        val dailyLow = daily.temperature2mMin

        val dailyList = dayTimes.indices.filter { i ->
            dailyHigh?.getOrNull(i) != null && dailyLow?.getOrNull(i) != null
        }.map { i ->
            DailyForecast(
                dayMillis = dayTimes[i] * 1000L,
                highC = dailyHigh!![i]!!,
                lowC = dailyLow!![i]!!,
                condition = conditionFor(dailyCodes?.getOrNull(i) ?: -1),
                chanceOfRain = dailyRain?.getOrNull(i) ?: 0,
                precipitationMm = listAt(daily.precipitationSum, i),
                precipitationHours = listAt(daily.precipitationHours, i),
                snowfallCm = listAt(daily.snowfallSum, i),
                sunshineSeconds = listAt(daily.sunshineDuration, i),
                daylightSeconds = listAt(daily.daylightDuration, i),
                windMaxKph = listAt(daily.windSpeed10mMax, i),
                windGustMaxKph = listAt(daily.windGusts10mMax, i),
                windDirectionDeg = listAt(daily.windDirection10mDominant, i),
                uvIndex = listAt(daily.uvIndexMax, i),
                sunriseMillis = daily.sunrise?.getOrNull(i)?.times(1000L),
                sunsetMillis = daily.sunset?.getOrNull(i)?.times(1000L),
            )
        }

        val minutely = json.minutely15?.let { block ->
            val minuteTimes = block.time
            val minuteRain = block.precipitation
            if (minuteTimes == null || minuteRain == null) return@let null
            minuteTimes.indices
                .mapNotNull { i ->
                    val mm = minuteRain.getOrNull(i) ?: return@mapNotNull null
                    MinutelyPrecipitation(minuteTimes[i] * 1000L, mm)
                }
                .filter { it.timeMillis + QUARTER_HOUR_MS > now }
                .takeIf { it.isNotEmpty() }
        }

        return WeatherSnapshot(
            locationName = place?.first.orEmpty(),
            region = place?.second.orEmpty(),
            tempC = temp,
            feelsLikeC = current.apparentTemperature ?: temp,
            condition = conditionFor(code),
            conditionText = strings.conditionText(code),
            isDay = current.isDay == 1,
            humidity = current.relativeHumidity2m,
            windKph = current.windSpeed10m ?: 0.0,
            chanceOfRain = dailyRain?.firstOrNull() ?: 0,
            highC = dailyHigh?.firstOrNull() ?: temp,
            lowC = dailyLow?.firstOrNull() ?: temp,
            hourly = hourlyList,
            alerts = emptyList(),
            updatedAt = now,
            providerId = id,
            extras = WeatherExtras(
                pressureHpa = current.surfacePressure,
                visibilityKm = listAt(hourly.visibility, currentHourIndex)?.div(1000.0),
                dewPointC = current.dewPoint2m,
                cloudCover = current.cloudCover,
                uvIndex = listAt(daily.uvIndexMax, 0),
                windGustKph = current.windGusts10m,
                windDirectionDeg = current.windDirection10m,
                precipitationMm = current.precipitation,
                sunriseMillis = daily.sunrise?.firstOrNull()?.times(1000L),
                sunsetMillis = daily.sunset?.firstOrNull()?.times(1000L),
                moonPhase = listAt(daily.moonPhase, 0),
                snowDepthCm = listAt(hourly.snowDepth, currentHourIndex)?.times(100.0),
                freezingLevelM = listAt(hourly.freezingLevelHeight, currentHourIndex),
                minutely = minutely,
            ),
            daily = dailyList,
            zoneId = json.timezone?.takeIf { it.isNotBlank() },
        )
    }

    internal fun conditionFor(code: Int): WeatherCondition = when (code) {
        0, 1 -> WeatherCondition.CLEAR
        2 -> WeatherCondition.PARTLY_CLOUDY
        3 -> WeatherCondition.CLOUDY
        45, 48 -> WeatherCondition.FOG
        51, 53, 55 -> WeatherCondition.DRIZZLE
        56, 57, 66, 67 -> WeatherCondition.SLEET
        61, 63, 80, 81 -> WeatherCondition.RAIN
        65, 82 -> WeatherCondition.HEAVY_RAIN
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        95, 96, 99 -> WeatherCondition.THUNDERSTORM
        else -> WeatherCondition.UNKNOWN
    }

    companion object {
        private const val HOUR_MS = 60 * 60 * 1000L
        private const val QUARTER_HOUR_MS = 15 * 60 * 1000L
        private const val MAX_FORECAST_HOURS = 24 * 7
    }
}

fun createHttpClient(): HttpClient = HttpClient {
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
            isLenient = true
        })
    }
}
