package tech.essentialsoftware.etter.shared.weather.model

import platform.Foundation.NSDate

internal actual fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()
