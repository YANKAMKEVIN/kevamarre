package dev.kevin.kevamarre.presentation

import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970
import kotlin.math.floor

private const val SECONDS_PER_DAY = 86_400.0

actual fun localEpochDay(): Long {
    val now = NSDate()
    val local = now.timeIntervalSince1970 + NSTimeZone.localTimeZone.secondsFromGMTForDate(now)
    return floor(local / SECONDS_PER_DAY).toLong()
}
