package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

data class CityCoord(
    val key: String,
    val nameEn: String,
    val nameBn: String,
    val lat: Double,
    val lng: Double,
    val tzOffsetHours: Double
)

data class PrayerEntry(
    val key: String,
    val nameEn: String,
    val nameBn: String,
    val hour: Int,
    val minute: Int
) {
    val totalMinutes: Int get() = hour * 60 + minute
    fun formatted(): String {
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val amPm = if (hour < 12) "AM" else "PM"
        return String.format("%d:%02d %s", h12, minute, amPm)
    }
}

data class DailyPrayerSchedule(
    val city: CityCoord,
    val method: PrayerMethod,
    val prayers: List<PrayerEntry>,
    val nextPrayer: PrayerEntry,
    val countdownText: String
)

object PrayerTimeCalculator {
    val cities: List<CityCoord> = listOf(
        CityCoord("dhaka", "Dhaka", "ঢাকা", 23.8103, 90.4125, 6.0),
        CityCoord("chittagong", "Chattogram", "চট্টগ্রাম", 22.3569, 91.7832, 6.0),
        CityCoord("sylhet", "Sylhet", "সিলেট", 24.8949, 91.8687, 6.0),
        CityCoord("rajshahi", "Rajshahi", "রাজশাহী", 24.3745, 88.6042, 6.0),
        CityCoord("khulna", "Khulna", "খুলনা", 22.8456, 89.5403, 6.0),
        CityCoord("barisal", "Barishal", "বরিশাল", 22.7010, 90.3535, 6.0),
        CityCoord("rangpur", "Rangpur", "রংপুর", 25.7439, 89.2752, 6.0),
        CityCoord("mymensingh", "Mymensingh", "ময়মনসিংহ", 24.7471, 90.4203, 6.0),
        CityCoord("makkah", "Makkah", "মক্কা", 21.3891, 39.8579, 3.0),
        CityCoord("madinah", "Madinah", "মদীনা", 24.5247, 39.5692, 3.0),
        CityCoord("london", "London", "লন্ডন", 51.5072, -0.1276, 0.0),
        CityCoord("new_york", "New York", "নিউ ইয়র্ক", 40.7128, -74.0060, -5.0)
    )

    fun getCity(key: String): CityCoord =
        cities.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: cities.first()

    fun calculate(
        cityKey: String,
        methodKey: String,
        nowMillis: Long = System.currentTimeMillis()
    ): DailyPrayerSchedule {
        val city = getCity(cityKey)
        val method = safeEnum(methodKey, PrayerMethod.KARACHI)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("GMT")).apply {
            timeInMillis = nowMillis + (city.tzOffsetHours * 3600_000).toLong()
        }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val curMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val curSeconds = cal.get(Calendar.SECOND)

        val (fajrAngle, ishaAngle, ishaFixedMin) = when (method) {
            PrayerMethod.KARACHI -> Triple(18.0, 18.0, 0)
            PrayerMethod.MWL -> Triple(18.0, 17.0, 0)
            PrayerMethod.UMM_AL_QURA -> Triple(18.5, 0.0, 90)
            PrayerMethod.ISNA -> Triple(15.0, 15.0, 0)
            PrayerMethod.EGYPT -> Triple(19.5, 17.5, 0)
        }

        val jd = julianDate(year, month, day) - city.lng / (15.0 * 24.0)
        val (decl, eqt) = sunPosition(jd)
        val noon = fixHour(12.0 + city.tzOffsetHours - city.lng / 15.0 - eqt)

        val fajr = noon - hourAngle(city.lat, decl, fajrAngle) / 15.0
        val sunrise = noon - hourAngle(city.lat, decl, 0.833) / 15.0
        val dhuhr = noon + 2.0 / 60.0 // slight precaution after zenith
        val asrFactor = if (method == PrayerMethod.KARACHI) 2.0 else 1.0 // Hanafi for Karachi
        val asrAngle = -Math.toDegrees(atan(1.0 / (asrFactor + tan(Math.toRadians(abs(city.lat - decl))))))
        val asr = noon + hourAngle(city.lat, decl, asrAngle) / 15.0
        val maghrib = noon + hourAngle(city.lat, decl, 0.833) / 15.0
        val isha = if (ishaFixedMin > 0) maghrib + ishaFixedMin / 60.0
        else noon + hourAngle(city.lat, decl, ishaAngle) / 15.0

        val entries = listOf(
            toEntry("fajr", "Fajr", "ফজর", fajr),
            toEntry("dhuhr", "Dhuhr", "যোহর", dhuhr),
            toEntry("asr", "Asr", "আসর", asr),
            toEntry("maghrib", "Maghrib", "মাগরিব", maghrib),
            toEntry("isha", "Isha", "ইশা", isha)
        )

        val upcoming = entries.firstOrNull { it.totalMinutes > curMinutes } ?: entries.first()
        val curTotalSec = curMinutes * 60 + curSeconds
        var targetSec = upcoming.totalMinutes * 60
        if (targetSec <= curTotalSec) targetSec += 24 * 3600
        val diff = targetSec - curTotalSec
        val hh = diff / 3600
        val mm = (diff % 3600) / 60
        val ss = diff % 60
        val countdown = String.format("%02d:%02d:%02d", hh, mm, ss)

        // Include sunrise mentally? Spec specifically lists 5 obligatory prayers.
        val _unused = sunrise
        return DailyPrayerSchedule(city, method, entries, upcoming, countdown)
    }

    private fun toEntry(key: String, en: String, bn: String, hoursFloat: Double): PrayerEntry {
        val h = fixHour(hoursFloat + 0.5 / 60.0)
        val hour = h.toInt().coerceIn(0, 23)
        val minute = ((h - hour) * 60.0).toInt().coerceIn(0, 59)
        return PrayerEntry(key, en, bn, hour, minute)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = (y / 100)
        val b = 2 - a + (a / 4)
        return (365.25 * (y + 4716)).toInt() + (30.6001 * (m + 1)).toInt() + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(Math.toRadians(g)) + 0.020 * sin(Math.toRadians(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = Math.toDegrees(atan2(cos(Math.toRadians(e)) * sin(Math.toRadians(l)), cos(Math.toRadians(l)))) / 15.0
        val decl = Math.toDegrees(asin(sin(Math.toRadians(e)) * sin(Math.toRadians(l))))
        val eqt = q / 15.0 - fixHour(ra)
        return decl to eqt
    }

    private fun hourAngle(lat: Double, decl: Double, angle: Double): Double {
        val num = -sin(Math.toRadians(angle)) - sin(Math.toRadians(lat)) * sin(Math.toRadians(decl))
        val den = cos(Math.toRadians(lat)) * cos(Math.toRadians(decl))
        val ratio = (num / den).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(ratio))
    }

    private fun fixAngle(a: Double): Double = ((a % 360.0) + 360.0) % 360.0
    private fun fixHour(h: Double): Double = ((h % 24.0) + 24.0) % 24.0
}
