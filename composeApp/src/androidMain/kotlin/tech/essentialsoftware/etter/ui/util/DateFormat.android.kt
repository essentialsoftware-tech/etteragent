package tech.essentialsoftware.etter.ui.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

actual fun formatHour(timeMillis: Long): String = try {
    Instant.ofEpochMilli(timeMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm"))
} catch (e: Exception) {
    "--:--"
}

actual fun formatDay(timeMillis: Long): String = try {
    Instant.ofEpochMilli(timeMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("EEE d MMM"))
} catch (e: Exception) {
    "--"
}
