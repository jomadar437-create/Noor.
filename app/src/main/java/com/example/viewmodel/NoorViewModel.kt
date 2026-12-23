package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Announcement
import com.example.data.AppBlockMode
import com.example.data.AppConfig
import com.example.data.AppUsageEntry
import com.example.data.BlockedApp
import com.example.data.BlockedWebsite
import com.example.data.DailyPrayerSchedule
import com.example.data.FamilyLink
import com.example.data.FavoriteHadith
import com.example.data.FocusModeType
import com.example.data.FocusSession
import com.example.data.Habit
import com.example.data.HabitCategory
import com.example.data.HadithItem
import com.example.data.InstalledAppInfo
import com.example.data.LocalPrefsStore
import com.example.data.LocalProtectionState
import com.example.data.LockdownSchedule
import com.example.data.NoorRepository
import com.example.data.PartnerLink
import com.example.data.PrayerTimeCalculator
import com.example.data.ProtectionLevel
import com.example.data.ProtectionLog
import com.example.data.SUPER_ADMIN_EMAIL
import com.example.data.UserProfile
import com.example.data.VerifiedHadithSeed
import com.example.data.WebsiteCategory
import com.example.services.NoorProtectionRuntime
import com.example.services.NotificationHelper
import com.example.services.SystemPermissionHelper
import com.example.services.SystemPermissionsSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class FocusTimerState(
    val mode: FocusModeType = FocusModeType.FOCUS,
    val plannedMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val running: Boolean = false
)

class NoorViewModel(
    private val repository: NoorRepository,
    private val prefsStore: LocalPrefsStore,
    private val currentUserId: String,
    private val currentUserEmail: String?,
    private val currentUserDisplayName: String?,
    private val emailVerified: Boolean
) : ViewModel() {

    val isSuperAdmin: Boolean
        get() = emailVerified && currentUserEmail.equals(SUPER_ADMIN_EMAIL, ignoreCase = true)

    private fun <T> Flow<T>.safeStateIn(initial: T, label: String): StateFlow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w("NoorVM", "Stream error ($label)", firestoreError ?: error)
            _toastMessage.value = (firestoreError ?: error).localizedMessage ?: "Sync error ($label)"
            emit(initial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val localPrefs: StateFlow<LocalProtectionState> = prefsStore.stateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalProtectionState())

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .safeStateIn(null, "profile")

    val blockedWebsites: StateFlow<List<BlockedWebsite>> = repository.observeBlockedWebsites(currentUserId)
        .safeStateIn(emptyList(), "websites")

    val blockedApps: StateFlow<List<BlockedApp>> = repository.observeBlockedApps(currentUserId)
        .safeStateIn(emptyList(), "apps")

    val focusSessions: StateFlow<List<FocusSession>> = repository.observeFocusSessions(currentUserId)
        .safeStateIn(emptyList(), "focus")

    val habits: StateFlow<List<Habit>> = repository.observeHabits(currentUserId)
        .safeStateIn(emptyList(), "habits")

    val lockdownSchedules: StateFlow<List<LockdownSchedule>> = repository.observeLockdownSchedules(currentUserId)
        .safeStateIn(emptyList(), "lockdown")

    val favoriteHadiths: StateFlow<List<FavoriteHadith>> = repository.observeFavoriteHadiths(currentUserId)
        .safeStateIn(emptyList(), "favorites")

    val protectionLogs: StateFlow<List<ProtectionLog>> = repository.observeProtectionLogs(currentUserId)
        .safeStateIn(emptyList(), "logs")

    val familyLinks: StateFlow<List<FamilyLink>> = repository.observeFamilyLinks(currentUserId)
        .safeStateIn(emptyList(), "family")

    val partnerLinks: StateFlow<List<PartnerLink>> = repository.observePartnerLinks(currentUserId)
        .safeStateIn(emptyList(), "partners")

    private val cloudHadiths: StateFlow<List<HadithItem>> = repository.observePublishedHadiths(currentUserId)
        .safeStateIn(emptyList(), "hadiths")

    val allHadiths: StateFlow<List<HadithItem>> = cloudHadiths
        .combine(MutableStateFlow(VerifiedHadithSeed.items)) { cloud, seed ->
            (cloud + seed).distinctBy { "${it.collectionName}_${it.hadithNumber}" }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), VerifiedHadithSeed.items)

    val announcements: StateFlow<List<Announcement>> = repository.observeAnnouncements(currentUserId)
        .safeStateIn(emptyList(), "announcements")

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(null)
        }
        .combine(MutableStateFlow(AppConfig())) { cloud, fallback -> cloud ?: fallback }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppConfig())

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _permissions = MutableStateFlow(SystemPermissionsSnapshot())
    val permissions: StateFlow<SystemPermissionsSnapshot> = _permissions.asStateFlow()

    private val _screenTimeTodayMinutes = MutableStateFlow(0)
    val screenTimeTodayMinutes: StateFlow<Int> = _screenTimeTodayMinutes.asStateFlow()

    private val _appUsageList = MutableStateFlow<List<AppUsageEntry>>(emptyList())
    val appUsageList: StateFlow<List<AppUsageEntry>> = _appUsageList.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _focusTimer = MutableStateFlow(FocusTimerState())
    val focusTimer: StateFlow<FocusTimerState> = _focusTimer.asStateFlow()

    private val _prayerSchedule = MutableStateFlow(PrayerTimeCalculator.calculate("dhaka", "KARACHI"))
    val prayerSchedule: StateFlow<DailyPrayerSchedule> = _prayerSchedule.asStateFlow()

    private val _showLockdownOverlay = MutableStateFlow(false)
    val showLockdownOverlay: StateFlow<Boolean> = _showLockdownOverlay.asStateFlow()

    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                displayName = currentUserDisplayName ?: "NOOR User",
                email = currentUserEmail,
                defaultLanguage = localPrefs.value.language,
                defaultTheme = localPrefs.value.themeMode
            )
        }
        // Keep Accessibility & Lockdown runtime mirrors updated
        viewModelScope.launch {
            blockedApps.collect { apps ->
                NoorProtectionRuntime.blockedPackages = apps.filter { it.enabled }.map { it.packageName }.toSet()
            }
        }
        viewModelScope.launch {
            localPrefs.collect { prefs ->
                NoorProtectionRuntime.reelsFlags = prefs.reelsFlags
                NoorProtectionRuntime.lockdownActive = prefs.manualLockdownActive
                if (prefs.manualLockdownActive) {
                    _showLockdownOverlay.value = true
                }
            }
        }
        // Live Prayer countdown ticker on Default dispatcher so first frame isn't delayed
        viewModelScope.launch(Dispatchers.Default) {
            delay(50L)
            while (true) {
                val city = userProfile.value?.prayerCity ?: "dhaka"
                val method = userProfile.value?.prayerMethod ?: "KARACHI"
                _prayerSchedule.value = PrayerTimeCalculator.calculate(city, method)
                delay(1000L)
            }
        }
    }

    fun clearToast() { _toastMessage.value = null }
    fun postToast(msg: String) { _toastMessage.value = msg }

    fun refreshSystemTelemetry(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            val snap = SystemPermissionHelper.checkAll(appContext)
            _permissions.value = snap
            val (total, entries) = SystemPermissionHelper.queryTodayUsage(appContext)
            _screenTimeTodayMinutes.value = total
            _appUsageList.value = entries
            if (_installedApps.value.isEmpty()) {
                _installedApps.value = SystemPermissionHelper.queryLauncherApps(appContext)
            }
        }
    }

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // --- THEME & LANGUAGE ---
    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            prefsStore.setThemeMode(mode)
            repository.updateProfileFields(mapOf("themeMode" to mode))
        }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            prefsStore.setLanguage(lang)
            repository.updateProfileFields(mapOf("language" to lang))
        }
    }

    // --- SAFE INTERNET / DNS / REELS / NOTIFICATIONS ---
    fun setProtectionLevel(level: ProtectionLevel) {
        viewModelScope.launch {
            prefsStore.applyProtectionLevel(level)
            repository.updateProfileFields(mapOf("protectionLevel" to level.name))
            _toastMessage.value = "Protection level: ${level.name}"
        }
    }

    fun toggleSafeFlag(key: String, enabled: Boolean) {
        viewModelScope.launch { prefsStore.setSafeFlag(key, enabled) }
    }

    fun setDnsPreset(preset: String, ip: String) {
        viewModelScope.launch {
            prefsStore.setDnsPreset(preset, ip)
            _toastMessage.value = "DNS updated: $ip"
        }
    }

    fun toggleReelsFlag(key: String, enabled: Boolean) {
        viewModelScope.launch { prefsStore.setReelsFlag(key, enabled) }
    }

    fun toggleNotificationFlag(key: String, enabled: Boolean) {
        viewModelScope.launch { prefsStore.setNotificationFlag(key, enabled) }
    }

    fun toggleAlertThreshold(percent: Int, enabled: Boolean) {
        viewModelScope.launch { prefsStore.setAlertThreshold(percent, enabled) }
    }

    fun setTamperLock(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setTamperLock(enabled)
            if (enabled) repository.logProtectionEvent("Protection Lock", "TAMPER", "TAMPER_ALERT")
        }
    }

    fun setAutoSilentPrayer(enabled: Boolean, durationMinutes: Int) {
        viewModelScope.launch { prefsStore.setAutoSilentPrayer(enabled, durationMinutes) }
    }

    fun setPrayerPreferences(cityKey: String, methodKey: String) {
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("prayerCity" to cityKey, "prayerMethod" to methodKey))
            _prayerSchedule.value = PrayerTimeCalculator.calculate(cityKey, methodKey)
        }
    }

    fun updateGoals(screenLimitMin: Int, focusGoalMin: Int) {
        viewModelScope.launch {
            repository.updateProfileFields(
                mapOf(
                    "dailyScreenLimitMinutes" to screenLimitMin.coerceIn(30, 960).toLong(),
                    "dailyFocusGoalMinutes" to focusGoalMin.coerceIn(15, 720).toLong()
                )
            )
        }
    }

    fun updateDisplayName(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("displayName" to name.trim().take(100)))
                .onSuccess { _toastMessage.value = "Profile updated" }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    // --- WEBSITE BLOCKER ---
    fun addWebsite(domain: String, category: WebsiteCategory, scheduled: Boolean, scheduleLabel: String) {
        viewModelScope.launch {
            repository.addBlockedWebsite(domain, category, scheduled, scheduleLabel)
                .onSuccess { _toastMessage.value = "Blocked: $domain" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to add website" }
        }
    }

    fun toggleWebsite(site: BlockedWebsite, enabled: Boolean) {
        viewModelScope.launch { repository.toggleBlockedWebsite(site.id, enabled) }
    }

    fun removeWebsite(site: BlockedWebsite) {
        viewModelScope.launch { repository.removeBlockedWebsite(site.id, site.domain) }
    }

    // --- APP BLOCKER ---
    fun upsertBlockedApp(pkg: String, label: String, mode: AppBlockMode, dailyLimit: Int, weeklyLimit: Int, enabled: Boolean) {
        viewModelScope.launch {
            repository.upsertBlockedApp(pkg, label, mode, dailyLimit, weeklyLimit, enabled)
                .onSuccess { _toastMessage.value = if (enabled) "App rule active: $label" else "App paused: $label" }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun removeBlockedApp(docId: String) {
        viewModelScope.launch { repository.removeBlockedApp(docId) }
    }

    // --- FOCUS TIMER ---
    fun selectFocusMode(mode: FocusModeType, customMinutes: Int = mode.defaultMinutes) {
        if (_focusTimer.value.running) return
        val mins = customMinutes.coerceIn(1, 240)
        _focusTimer.value = FocusTimerState(mode, mins, mins * 60, false)
    }

    fun toggleFocusTimer(context: Context) {
        val current = _focusTimer.value
        if (current.running) {
            timerJob?.cancel()
            _focusTimer.value = current.copy(running = false)
            return
        }
        _focusTimer.value = current.copy(running = true)
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_focusTimer.value.remainingSeconds > 0 && _focusTimer.value.running) {
                delay(1000L)
                _focusTimer.value = _focusTimer.value.copy(
                    remainingSeconds = (_focusTimer.value.remainingSeconds - 1).coerceAtLeast(0)
                )
            }
            if (_focusTimer.value.remainingSeconds == 0 && _focusTimer.value.running) {
                val finished = _focusTimer.value
                _focusTimer.value = finished.copy(running = false, remainingSeconds = finished.plannedMinutes * 60)
                repository.recordFocusSession(finished.mode, finished.plannedMinutes, finished.plannedMinutes, true, "Completed")
                NotificationHelper.showNotification(
                    context,
                    5001,
                    "NOOR Focus Complete",
                    "You completed ${finished.plannedMinutes} minutes of ${finished.mode.name} mode."
                )
                _toastMessage.value = "Focus session completed! (+${finished.plannedMinutes} min)"
            }
        }
    }

    fun resetFocusTimer() {
        timerJob?.cancel()
        val cur = _focusTimer.value
        val elapsedMin = ((cur.plannedMinutes * 60 - cur.remainingSeconds) / 60)
        if (elapsedMin >= 1) {
            viewModelScope.launch {
                repository.recordFocusSession(cur.mode, cur.plannedMinutes, elapsedMin, false, "Stopped early")
            }
        }
        _focusTimer.value = cur.copy(running = false, remainingSeconds = cur.plannedMinutes * 60)
    }

    // --- DEVICE LOCKDOWN ---
    fun addLockdownSchedule(label: String, startH: Int, startM: Int, endH: Int, endM: Int, days: List<Int>) {
        viewModelScope.launch {
            repository.addLockdownSchedule(label, startH, startM, endH, endM, days)
                .onSuccess { _toastMessage.value = "Lockdown schedule saved" }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun toggleLockdownSchedule(schedule: LockdownSchedule, enabled: Boolean, paused: Boolean) {
        viewModelScope.launch { repository.updateLockdownScheduleToggle(schedule.id, enabled, paused) }
    }

    fun deleteLockdownSchedule(id: String) {
        viewModelScope.launch { repository.deleteLockdownSchedule(id) }
    }

    fun setManualLockdown(active: Boolean) {
        viewModelScope.launch {
            prefsStore.setManualLockdown(active)
            _showLockdownOverlay.value = active
            repository.logProtectionEvent(
                if (active) "Manual Lockdown Started" else "Manual Lockdown Ended",
                "LOCKDOWN",
                if (active) "LOCKDOWN_START" else "LOCKDOWN_END"
            )
        }
    }

    fun isWithinScheduledLockdown(): Boolean {
        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val dayIdx = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1L
            Calendar.TUESDAY -> 2L
            Calendar.WEDNESDAY -> 3L
            Calendar.THURSDAY -> 4L
            Calendar.FRIDAY -> 5L
            Calendar.SATURDAY -> 6L
            else -> 7L
        }
        return lockdownSchedules.value.any { sch ->
            if (!sch.enabled || sch.paused || !sch.activeDays.contains(dayIdx)) return@any false
            val start = sch.startHour.toInt() * 60 + sch.startMinute.toInt()
            val end = sch.endHour.toInt() * 60 + sch.endMinute.toInt()
            if (start <= end) nowMin in start until end
            else nowMin >= start || nowMin < end
        }
    }

    // --- HABITS ---
    fun addHabit(title: String, category: HabitCategory, target: Int) {
        viewModelScope.launch {
            repository.addHabit(title, category, target)
                .onSuccess { _toastMessage.value = "Habit created" }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun toggleHabitToday(habit: Habit) {
        viewModelScope.launch { repository.toggleHabitToday(habit, todayKey()) }
    }

    fun deleteHabit(id: String) {
        viewModelScope.launch { repository.deleteHabit(id) }
    }

    // --- HADITH FAVORITES ---
    fun toggleFavoriteHadith(item: HadithItem) {
        val isFav = favoriteHadiths.value.any { it.hadithKey == item.id }
        viewModelScope.launch {
            repository.toggleFavoriteHadith(item, isFav)
                .onSuccess { _toastMessage.value = if (isFav) "Removed from favorites" else "Saved to favorites" }
        }
    }

    // --- PARENTAL & PARTNER ---
    fun createFamilyLink(childLabel: String, dailyLimit: Int) {
        viewModelScope.launch {
            repository.createFamilyLink(childLabel, dailyLimit)
                .onSuccess { code -> _toastMessage.value = "Family link code created: $code" }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun updateFamilyLink(link: FamilyLink, status: String, limit: Int) {
        viewModelScope.launch { repository.updateFamilyLink(link.id, status, limit) }
    }

    fun deleteFamilyLink(id: String) {
        viewModelScope.launch { repository.deleteFamilyLink(id) }
    }

    fun createPartnerLink(label: String, shareFocus: Boolean, shareHabits: Boolean, shareScreenTime: Boolean) {
        viewModelScope.launch {
            repository.createPartnerLink(label, shareFocus, shareHabits, shareScreenTime)
                .onSuccess { code -> _toastMessage.value = "Partner invite code: $code" }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun updatePartnerSharing(link: PartnerLink, focus: Boolean, habits: Boolean, screen: Boolean) {
        viewModelScope.launch { repository.updatePartnerSharing(link.id, focus, habits, screen) }
    }

    fun deletePartnerLink(id: String) {
        viewModelScope.launch { repository.deletePartnerLink(id) }
    }

    // --- ADMIN OPERATIONS ---
    fun adminLoadUsers() {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            repository.adminFetchAllUsers()
                .onSuccess { _adminUsers.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun adminToggleSuspend(target: UserProfile) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            repository.adminSetUserSuspended(target.userId, !target.suspended)
                .onSuccess {
                    _toastMessage.value = if (!target.suspended) "Account suspended" else "Account restored"
                    adminLoadUsers()
                }
        }
    }

    fun adminPublishHadith(item: HadithItem) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            repository.adminPublishHadith(item)
                .onSuccess { _toastMessage.value = "Verified Hadith published" }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun adminPublishAnnouncement(titleBn: String, titleEn: String, bodyBn: String, bodyEn: String, category: String) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            repository.adminPublishAnnouncement(titleBn, titleEn, bodyBn, bodyEn, category)
                .onSuccess { _toastMessage.value = "Announcement published" }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun adminUpdateDeveloperProfile(name: String, title: String, fbUrl: String, bioBn: String, bioEn: String) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            repository.adminUpdateDeveloperConfig(name, title, fbUrl, bioBn, bioEn)
                .onSuccess { _toastMessage.value = "Developer profile updated" }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    // --- EXPORT & ACCOUNT DELETION ---
    fun buildExportJson(): String {
        val obj = JSONObject()
        obj.put("app", "NOOR")
        obj.put("userId", currentUserId)
        obj.put("habitsCount", habits.value.size)
        obj.put("blockedWebsites", JSONArray(blockedWebsites.value.map { it.domain }))
        obj.put("blockedApps", JSONArray(blockedApps.value.map { it.packageName }))
        obj.put("focusSessionsCount", focusSessions.value.size)
        obj.put("lockdownSchedulesCount", lockdownSchedules.value.size)
        return obj.toString(2)
    }

    fun deleteProfile(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAccountProfile()
                .onSuccess {
                    _toastMessage.value = "Profile data deleted"
                    onDone()
                }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
