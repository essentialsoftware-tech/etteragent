package tech.essentialsoftware.etter.ui.screens.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.essentialsoftware.etter.shared.weather.WeatherRepository
import tech.essentialsoftware.etter.shared.weather.model.DailyForecast
import tech.essentialsoftware.etter.shared.weather.model.HourlyForecast
import tech.essentialsoftware.etter.shared.weather.model.WeatherCondition
import tech.essentialsoftware.etter.shared.weather.model.WeatherLocation
import tech.essentialsoftware.etter.shared.weather.model.WeatherSnapshot
import tech.essentialsoftware.etter.ui.util.formatDay
import tech.essentialsoftware.etter.ui.util.formatHour

@Composable
fun WeatherScreen(
    repository: WeatherRepository,
    location: WeatherLocation = WeatherLocation(40.7128, -74.0060, "New York"),
    modifier: Modifier = Modifier,
) {
    val state by repository.state.collectAsState()

    LaunchedEffect(location) {
        repository.refresh(location)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            state.loading && state.snapshot == null -> {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(16.dp))
                Text("Loading weather...")
            }
            state.error != null && state.snapshot == null -> {
                Text(
                    text = "Error: ${state.error}",
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            state.snapshot != null -> {
                WeatherContent(snapshot = state.snapshot!!)
            }
        }
    }
}

@Composable
private fun WeatherContent(
    snapshot: WeatherSnapshot,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            CurrentWeatherCard(snapshot)
        }
        item {
            Text(
                text = "Hourly Forecast",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            )
        }
        items(snapshot.hourly.take(24)) { hour ->
            HourlyItem(hour)
        }
        snapshot.daily?.let { daily ->
            item {
                Text(
                    text = "7-Day Forecast",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                )
            }
            items(daily) { day ->
                DailyItem(day)
            }
        }
    }
}

@Composable
private fun CurrentWeatherCard(snapshot: WeatherSnapshot) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = snapshot.locationName.ifBlank { "Unknown location" },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${snapshot.tempC.toInt()}°",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 56.sp),
                fontWeight = FontWeight.Light,
            )
            Text(
                text = snapshot.conditionText,
                style = MaterialTheme.typography.titleLarge,
            )
            if (snapshot.region.isNotBlank()) {
                Text(
                    text = snapshot.region,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                WeatherDetail("Feels like", "${snapshot.feelsLikeC.toInt()}°")
                WeatherDetail("Humidity", "${snapshot.humidity ?: 0}%")
                WeatherDetail("Wind", "${snapshot.windKph.toInt()} km/h")
            }
        }
    }
}

@Composable
private fun WeatherDetail(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HourlyItem(hour: HourlyForecast) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatHour(hour.timeMillis),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = conditionLabel(hour.condition),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(2f),
        )
        if (hour.chanceOfRain > 0) {
            Text(
                text = "${hour.chanceOfRain}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = "${hour.tempC.toInt()}°",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun DailyItem(day: DailyForecast) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatDay(day.dayMillis),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1.5f),
        )
        Text(
            text = conditionLabel(day.condition),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(2f),
        )
        if (day.chanceOfRain > 0) {
            Text(
                text = "${day.chanceOfRain}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
            Text(
                text = "${day.lowC.toInt()}°",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = " / ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${day.highC.toInt()}°",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private fun conditionLabel(condition: WeatherCondition): String = when (condition) {
    WeatherCondition.CLEAR -> "Clear"
    WeatherCondition.PARTLY_CLOUDY -> "Partly cloudy"
    WeatherCondition.CLOUDY -> "Cloudy"
    WeatherCondition.FOG -> "Fog"
    WeatherCondition.DRIZZLE -> "Drizzle"
    WeatherCondition.RAIN -> "Rain"
    WeatherCondition.HEAVY_RAIN -> "Heavy rain"
    WeatherCondition.SLEET -> "Sleet"
    WeatherCondition.SNOW -> "Snow"
    WeatherCondition.HAIL -> "Hail"
    WeatherCondition.THUNDERSTORM -> "Thunderstorm"
    WeatherCondition.UNKNOWN -> "Unknown"
}
