package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val OFFICIAL_FACEBOOK_URL = "https://www.facebook.com/share/1DPJyCZeA1/"
const val SUPER_ADMIN_EMAIL = "zihad21523@gmail.com"
const val APP_VERSION_NAME = "1.0.0"

enum class ProtectionLevel { BASIC, MODERATE, STRONG }
enum class WebsiteCategory { ADULT, GAMBLING, DATING, MALWARE, PHISHING, SCAM, ADS, TRACKER, SOCIAL, CUSTOM }
enum class AppBlockMode { QUICK, ALWAYS, SCHEDULED, STUDY, WORK, SLEEP }
enum class FocusModeType(val defaultMinutes: Int) {
    FOCUS(25), POMODORO(25), STUDY(45), WORK(50), SLEEP(60), CUSTOM(30)
}
enum class HabitCategory { ISLAMIC, FOCUS, HEALTH, DIGITAL, STUDY }
enum class PrayerMethod { KARACHI, MWL, UMM_AL_QURA, ISNA, EGYPT }

inline fun <reified T : Enum<T>> safeEnum(raw: String?, fallback: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: fallback

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val role: String = "USER",
    val language: String = "bn",
    val themeMode: String = "dark",
    val protectionLevel: String = "MODERATE",
    val dailyScreenLimitMinutes: Long = 240L,
    val dailyFocusGoalMinutes: Long = 120L,
    val prayerCity: String = "dhaka",
    val prayerMethod: String = "KARACHI",
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedWebsite(
    @DocumentId val id: String = "",
    val userId: String = "",
    val domain: String = "",
    val category: String = "CUSTOM",
    val enabled: Boolean = true,
    val scheduled: Boolean = false,
    val scheduleLabel: String = "Always",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedApp(
    @DocumentId val id: String = "",
    val userId: String = "",
    val packageName: String = "",
    val appName: String = "",
    val mode: String = "ALWAYS",
    val dailyLimitMinutes: Long = 30L,
    val weeklyLimitMinutes: Long = 210L,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "FOCUS",
    val plannedMinutes: Long = 25L,
    val completedMinutes: Long = 0L,
    val completed: Boolean = false,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "ISLAMIC",
    val targetPerDay: Long = 1L,
    val streak: Long = 0L,
    val completedDates: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LockdownSchedule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val startHour: Long = 22L,
    val startMinute: Long = 0L,
    val endHour: Long = 9L,
    val endMinute: Long = 0L,
    val activeDays: List<Long> = listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L),
    val enabled: Boolean = true,
    val paused: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteHadith(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hadithKey: String = "",
    val collectionName: String = "",
    val hadithNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProtectionLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val target: String = "",
    val category: String = "",
    val action: String = "BLOCKED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyLink(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val childUid: String? = null,
    val childLabel: String = "",
    val inviteCode: String = "",
    val dailyLimitMinutes: Long = 120L,
    val remoteBlockedSites: List<String> = emptyList(),
    val remoteBlockedApps: List<String> = emptyList(),
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PartnerLink(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val partnerUid: String? = null,
    val partnerLabel: String = "",
    val inviteCode: String = "",
    val shareFocus: Boolean = true,
    val shareHabits: Boolean = true,
    val shareScreenTime: Boolean = false,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HadithItem(
    @DocumentId val id: String = "",
    val arabicText: String = "",
    val bengaliPronunciation: String = "",
    val bengaliTranslation: String = "",
    val bengaliSimpleMeaning: String = "",
    val englishTranslation: String? = null,
    val collectionName: String = "",
    val hadithNumber: String = "",
    val authenticity: String = "Sahih",
    val sourceReference: String = "",
    val category: String = "General",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val titleBn: String = "",
    val titleEn: String = "",
    val bodyBn: String = "",
    val bodyEn: String = "",
    val category: String = "REMINDER",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val developerName: String = "Mohammad Zihad",
    val developerTitle: String = "Developer of NOOR",
    val facebookUrl: String = OFFICIAL_FACEBOOK_URL,
    val developerBioBn: String? = "NOOR (نور) এর প্রতিষ্ঠাতা ও ডেভেলপার। সবার জন্য সম্পূর্ণ ফ্রি ডিজিটাল সুরক্ষা, আত্মনিয়ন্ত্রণ এবং ইসলামিক জীবনধারার সহায়ক প্ল্যাটফর্ম।",
    val developerBioEn: String? = "Founder and Developer of NOOR (نور). Building a 100% free digital protection, self-control, and Islamic lifestyle companion.",
    val appVersion: String = APP_VERSION_NAME,
    val maintenanceMessage: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class LocalProtectionState(
    val themeMode: String = "dark",
    val language: String = "bn",
    val dnsPreset: String = "CLEANBROWSING_FAMILY",
    val customDns: String = "185.228.168.168",
    val safeInternetFlags: Map<String, Boolean> = defaultSafeInternetFlags(),
    val reelsFlags: Map<String, Boolean> = defaultReelsFlags(),
    val notificationFlags: Map<String, Boolean> = defaultNotificationFlags(),
    val alert50: Boolean = true,
    val alert80: Boolean = true,
    val alert90: Boolean = true,
    val tamperLockEnabled: Boolean = false,
    val manualLockdownActive: Boolean = false,
    val autoSilentPrayer: Boolean = false,
    val silentDurationMinutes: Int = 20
)

fun defaultSafeInternetFlags(): Map<String, Boolean> = linkedMapOf(
    "adult" to true,
    "porn" to true,
    "gambling" to true,
    "dating" to true,
    "phishing" to true,
    "malware" to true,
    "scam" to true,
    "ads" to false,
    "trackers" to true,
    "custom_dns" to false,
    "google_safe_search" to true,
    "bing_safe_search" to true,
    "youtube_restricted" to true,
    "wifi_protection" to true,
    "mobile_data_protection" to true
)

fun defaultReelsFlags(): Map<String, Boolean> = linkedMapOf(
    "facebook_reels" to false,
    "instagram_reels" to false,
    "youtube_shorts" to false,
    "whatsapp_status" to false,
    "tiktok" to false,
    "telegram_search" to false
)

fun defaultNotificationFlags(): Map<String, Boolean> = linkedMapOf(
    "daily_hadith" to true,
    "prayer_alerts" to true,
    "focus_reminders" to true,
    "lockdown_alerts" to true,
    "screen_time_alerts" to true,
    "habit_reminders" to true,
    "protection_alerts" to true,
    "daily_reports" to true,
    "parental_alerts" to true
)

data class AppUsageEntry(
    val packageName: String,
    val appName: String,
    val minutesToday: Int
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
