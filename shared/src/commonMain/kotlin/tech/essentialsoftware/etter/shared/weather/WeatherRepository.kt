package tech.essentialsoftware.etter.shared.weather

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tech.essentialsoftware.etter.shared.weather.model.CityResult
import tech.essentialsoftware.etter.shared.weather.model.WeatherLocation
import tech.essentialsoftware.etter.shared.weather.model.WeatherState
import tech.essentialsoftware.etter.shared.weather.model.WeatherError
import tech.essentialsoftware.etter.shared.weather.provider.EnglishWeatherStrings
import tech.essentialsoftware.etter.shared.weather.provider.WeatherProvider
import tech.essentialsoftware.etter.shared.weather.provider.WeatherProviderException
import tech.essentialsoftware.etter.shared.weather.provider.WeatherStrings
import tech.essentialsoftware.etter.shared.weather.provider.openmeteo.OpenMeteoProvider
import tech.essentialsoftware.etter.shared.weather.provider.openmeteo.createHttpClient

class WeatherRepository(
    private val strings: WeatherStrings = EnglishWeatherStrings(),
) {
    private val httpClient = createHttpClient()
    private val mutex = Mutex()

    private val _state = MutableStateFlow(WeatherState())
    val state: StateFlow<WeatherState> = _state.asStateFlow()

    private var loaded = false
    val isLoaded: Boolean get() = loaded

    private val providers: List<WeatherProvider> by lazy {
        listOf(
            OpenMeteoProvider(httpClient, strings),
        )
    }

    fun providerById(id: String): WeatherProvider? = providers.firstOrNull { it.id == id }

    suspend fun ensureLoaded() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            loaded = true
        }
    }

    suspend fun refresh(
        location: WeatherLocation,
        providerId: String = "openmeteo",
        apiKey: String? = null,
        force: Boolean = false,
    ): Boolean {
        val provider = providerById(providerId) ?: return false
        _state.update { it.copy(loading = true, error = null) }
        return try {
            val snapshot = provider.fetch(location, apiKey)
            _state.update { WeatherState(snapshot = snapshot, loading = false) }
            true
        } catch (e: WeatherProviderException) {
            val error = when (e.reason) {
                WeatherProviderException.Reason.MISSING_API_KEY -> WeatherError.MissingApiKey
                WeatherProviderException.Reason.INVALID_API_KEY -> WeatherError.InvalidApiKey
                WeatherProviderException.Reason.RATE_LIMITED -> WeatherError.RateLimited
                WeatherProviderException.Reason.NETWORK -> WeatherError.Network
                else -> WeatherError.Unknown(e.message)
            }
            _state.update { it.copy(loading = false, error = error) }
            false
        } catch (e: Exception) {
            _state.update {
                it.copy(loading = false, error = WeatherError.Unknown(e.message))
            }
            false
        }
    }

    suspend fun searchCities(query: String, providerId: String = "openmeteo"): List<CityResult> {
        val provider = providerById(providerId) ?: return emptyList()
        return provider.searchCities(query)
    }
}
