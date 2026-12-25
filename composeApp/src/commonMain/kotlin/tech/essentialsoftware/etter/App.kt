package tech.essentialsoftware.etter

import androidx.compose.runtime.Composable
import tech.essentialsoftware.etter.shared.weather.WeatherRepository
import tech.essentialsoftware.etter.ui.screens.weather.WeatherScreen
import tech.essentialsoftware.etter.ui.theme.EtterTheme

@Composable
fun App() {
    EtterTheme {
        WeatherScreen(
            repository = rememberWeatherRepository(),
        )
    }
}

@Composable
private fun rememberWeatherRepository(): WeatherRepository {
    return androidx.compose.runtime.remember { WeatherRepository() }
}
