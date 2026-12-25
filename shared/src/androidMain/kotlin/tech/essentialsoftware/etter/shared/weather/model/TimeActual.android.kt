package tech.essentialsoftware.etter.shared.weather.model

import java.time.Instant

internal actual fun currentTimeMillis(): Long = Instant.now().toEpochMilli()
