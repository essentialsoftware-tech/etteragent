package tech.essentialsoftware.etter.ui.util

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter

actual fun formatHour(timeMillis: Long): String {
    val formatter = NSDateFormatter()
    formatter.dateFormat = "HH:mm"
    return formatter.stringFromDate(NSDate(timeIntervalSince1970 = timeMillis / 1000.0))
}

actual fun formatDay(timeMillis: Long): String {
    val formatter = NSDateFormatter()
    formatter.dateFormat = "EEE d MMM"
    return formatter.stringFromDate(NSDate(timeIntervalSince1970 = timeMillis / 1000.0))
}
