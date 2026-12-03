package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

object Formatters {

    fun formatDuration(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h 00m"
            minutes > 0 && seconds > 0 -> "${minutes}m ${seconds}s"
            minutes > 0 -> "${minutes}m"
            else -> "${seconds}s"
        }
    }

    fun formatTimerClock(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDataMb(megabytes: Double): String {
        val safe = megabytes.coerceAtLeast(0.0)
        return if (safe >= 1024.0) {
            String.format(Locale.US, "%.2f GB", safe / 1024.0)
        } else if (safe >= 100.0) {
            String.format(Locale.US, "%.0f MB", safe)
        } else {
            String.format(Locale.US, "%.1f MB", safe)
        }
    }

    fun formatDataGbOnly(megabytes: Double): String {
        val gb = megabytes.coerceAtLeast(0.0) / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    fun formatPercent(value: Float): String {
        val clamped = value.coerceIn(0f, 100f)
        return "${((clamped * 10f).roundToInt() / 10f)}%"
    }

    fun formatTimeOfDay(millis: Long): String {
        val sdf = SimpleDateFormat("hh:mm:ss a", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
        return sdf.format(Date(millis))
    }

    fun formatShortTime(millis: Long): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
        return sdf.format(Date(millis))
    }

    fun localTimeZoneLabel(): String {
        val tz = TimeZone.getDefault()
        return tz.id
    }
}
