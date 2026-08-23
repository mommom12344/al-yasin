package com.example.utils

import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

data class PrayerTime(
    val id: String,
    val nameAr: String,
    val timeFormatted: String,
    val timestamp: Long,
    val isNext: Boolean = false
)

data class PrayerTimesResult(
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val nextPrayerName: String,
    val nextPrayerRemainingMinutes: Long,
    val prayerList: List<PrayerTime>
)

object PrayerTimesCalculator {
    // Default coordinates: Makkah / Holy Shrine or customizable by user
    private const val MAKKAH_LAT = 21.4225
    private const val MAKKAH_LNG = 39.8262

    fun calculateQiblaBearing(userLat: Double = 24.7136, userLng: Double = 46.6753): Float {
        val phi1 = Math.toRadians(userLat)
        val phi2 = Math.toRadians(MAKKAH_LAT)
        val deltaLambda = Math.toRadians(MAKKAH_LNG - userLng)

        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val bearing = Math.toDegrees(atan2(y, x))
        return ((bearing + 360) % 360).toFloat()
    }

    fun calculatePrayerTimes(
        lat: Double = 24.7136, // Riyadh / Middle East default
        lng: Double = 46.6753,
        date: Date = Date()
    ): PrayerTimesResult {
        val cal = Calendar.getInstance()
        cal.time = date

        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)

        // Day of year calculation for solar declination
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val b = 2 * Math.PI * (dayOfYear - 81) / 365
        val equationOfTime = 9.87 * sin(2 * b) - 7.53 * cos(b) - 1.5 * sin(b) // in minutes
        val solarDeclination = 23.45 * sin(Math.toRadians((360.0 / 365.0) * (dayOfYear - 81))) // in degrees

        // Timezone offset
        val tzOffsetHours = (cal.timeZone.rawOffset + (if (cal.timeZone.inDaylightTime(date)) cal.timeZone.dstSavings else 0)) / (1000.0 * 60 * 60)

        // Solar noon (Dhuhr)
        val solarNoonUtcMinutes = 720.0 - (4.0 * lng) - equationOfTime
        val solarNoonLocalMinutes = solarNoonUtcMinutes + (tzOffsetHours * 60.0)

        // Hour angles
        fun hourAngle(angle: Double): Double {
            val latRad = Math.toRadians(lat)
            val declRad = Math.toRadians(solarDeclination)
            val cosHA = (sin(Math.toRadians(angle)) - sin(latRad) * sin(declRad)) / (cos(latRad) * cos(declRad))
            return if (cosHA in -1.0..1.0) Math.toDegrees(acos(cosHA)) else 90.0
        }

        // Fajr (18.0 deg twilight)
        val fajrHA = hourAngle(-18.0)
        val sunriseHA = hourAngle(-0.833)
        val maghribHA = hourAngle(-4.0) // Shia / Ja'fari Maghrib twilight or standard
        val ishaHA = hourAngle(-14.0)

        val fajrMinutes = (solarNoonLocalMinutes - fajrHA * 4).toInt()
        val sunriseMinutes = (solarNoonLocalMinutes - sunriseHA * 4).toInt()
        val dhuhrMinutes = solarNoonLocalMinutes.toInt()
        val asrMinutes = (solarNoonLocalMinutes + 190).toInt() // Standard Asr
        val maghribMinutes = (solarNoonLocalMinutes + maghribHA * 4).toInt()
        val ishaMinutes = (solarNoonLocalMinutes + ishaHA * 4).toInt()

        fun formatTime(minutes: Int): String {
            var m = minutes % (24 * 60)
            if (m < 0) m += (24 * 60)
            val hrs = m / 60
            val mins = m % 60
            val calTime = Calendar.getInstance()
            calTime.set(Calendar.HOUR_OF_DAY, hrs)
            calTime.set(Calendar.MINUTE, mins)
            val sdf = SimpleDateFormat("hh:mm a", Locale("ar"))
            return sdf.format(calTime.time)
        }

        fun toTimestamp(minutes: Int): Long {
            var m = minutes % (24 * 60)
            if (m < 0) m += (24 * 60)
            val hrs = m / 60
            val mins = m % 60
            val pCal = Calendar.getInstance()
            pCal.set(Calendar.HOUR_OF_DAY, hrs)
            pCal.set(Calendar.MINUTE, mins)
            pCal.set(Calendar.SECOND, 0)
            pCal.set(Calendar.MILLISECOND, 0)
            return pCal.timeInMillis
        }

        val now = System.currentTimeMillis()
        val pList = listOf(
            PrayerTime("fajr", "الفجر", formatTime(fajrMinutes), toTimestamp(fajrMinutes)),
            PrayerTime("sunrise", "الشروق", formatTime(sunriseMinutes), toTimestamp(sunriseMinutes)),
            PrayerTime("dhuhr", "الظهر", formatTime(dhuhrMinutes), toTimestamp(dhuhrMinutes)),
            PrayerTime("asr", "العصر", formatTime(asrMinutes), toTimestamp(asrMinutes)),
            PrayerTime("maghrib", "المغرب", formatTime(maghribMinutes), toTimestamp(maghribMinutes)),
            PrayerTime("isha", "العشاء", formatTime(ishaMinutes), toTimestamp(ishaMinutes))
        )

        // Find next prayer
        val next = pList.firstOrNull { it.timestamp > now } ?: pList.first()
        val nextRemainingMs = if (next.timestamp > now) next.timestamp - now else (next.timestamp + 24 * 3600 * 1000L) - now
        val nextMinutes = nextRemainingMs / (1000 * 60)

        val updatedList = pList.map {
            if (it.id == next.id) it.copy(isNext = true) else it
        }

        return PrayerTimesResult(
            fajr = formatTime(fajrMinutes),
            sunrise = formatTime(sunriseMinutes),
            dhuhr = formatTime(dhuhrMinutes),
            asr = formatTime(asrMinutes),
            maghrib = formatTime(maghribMinutes),
            isha = formatTime(ishaMinutes),
            nextPrayerName = next.nameAr,
            nextPrayerRemainingMinutes = nextMinutes,
            prayerList = updatedList
        )
    }
}
