package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.random.Random

class NoorRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google first.")

    private fun <T> Flow<T>.logAndRethrow(uid: String, path: String, op: OperationType): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- USER PROFILE ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, path, OperationType.GET)
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String?,
        defaultLanguage: String,
        defaultTheme: String
    ): Result<Unit> = runMutation(OperationType.WRITE) {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid)
        val existing = ref.get().await()
        if (!existing.exists()) {
            val safeName = displayName.trim().ifBlank { "NOOR User" }.take(100)
            val payload = hashMapOf<String, Any?>(
                "userId" to uid,
                "displayName" to safeName,
                "email" to email?.take(180),
                "role" to "USER",
                "language" to if (defaultLanguage == "en") "en" else "bn",
                "themeMode" to if (defaultTheme in listOf("system", "light", "dark")) defaultTheme else "dark",
                "protectionLevel" to "MODERATE",
                "dailyScreenLimitMinutes" to 240L,
                "dailyFocusGoalMinutes" to 120L,
                "prayerCity" to "dhaka",
                "prayerMethod" to "KARACHI",
                "suspended" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
        }
        "users/$uid"
    }

    suspend fun updateProfileFields(updates: Map<String, Any>): Result<Unit> =
        runMutation(OperationType.UPDATE) {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            val payload = updates.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(payload).await()
            ref.path
        }

    // --- BLOCKED WEBSITES ---
    fun observeBlockedWebsites(userId: String): Flow<List<BlockedWebsite>> = flow {
        val path = "users/$userId/blocked_websites"
        emitAll(
            db.collection("users").document(userId).collection("blocked_websites")
                .snapshots()
                .map { snap -> snap.toObjects(BlockedWebsite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    suspend fun addBlockedWebsite(domain: String, category: WebsiteCategory, scheduled: Boolean, scheduleLabel: String): Result<Unit> =
        runMutation(OperationType.CREATE) {
            val uid = requireUserId()
            val clean = domain.trim().lowercase(Locale.US)
                .removePrefix("https://").removePrefix("http://").removePrefix("www.").substringBefore("/")
            require(clean.length in 3..200 && clean.contains(".")) { "Enter a valid domain (e.g. example.com)" }
            val ref = db.collection("users").document(uid).collection("blocked_websites").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "domain" to clean,
                    "category" to category.name,
                    "enabled" to true,
                    "scheduled" to scheduled,
                    "scheduleLabel" to scheduleLabel.ifBlank { "Always" }.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logProtectionEventInternal(uid, clean, category.name, "BLOCKED")
            ref.path
        }

    suspend fun toggleBlockedWebsite(siteId: String, enabled: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE) {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("blocked_websites").document(siteId)
            ref.update(mapOf("enabled" to enabled, "updatedAt" to FieldValue.serverTimestamp())).await()
            ref.path
        }

    suspend fun removeBlockedWebsite(siteId: String, domain: String): Result<Unit> =
        runMutation(OperationType.DELETE) {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("blocked_websites").document(siteId)
            ref.delete().await()
            logProtectionEventInternal(uid, domain, "WEBSITE", "UNBLOCKED")
            ref.path
        }

    // --- BLOCKED APPS ---
    fun observeBlockedApps(userId: String): Flow<List<BlockedApp>> = flow {
        val path = "users/$userId/blocked_apps"
        emitAll(
            db.collection("users").document(userId).collection("blocked_apps")
                .snapshots()
                .map { snap -> snap.toObjects(BlockedApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    suspend fun upsertBlockedApp(
        packageName: String,
        appName: String,
        mode: AppBlockMode,
        dailyLimitMinutes: Int,
        weeklyLimitMinutes: Int,
        enabled: Boolean
    ): Result<Unit> = runMutation(OperationType.WRITE) {
        val uid = requireUserId()
        val safeDocId = packageName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
        val ref = db.collection("users").document(uid).collection("blocked_apps").document(safeDocId)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "appName" to appName.take(100),
                    "mode" to mode.name,
                    "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(0, 1440).toLong(),
                    "weeklyLimitMinutes" to weeklyLimitMinutes.coerceIn(0, 10080).toLong(),
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "packageName" to packageName.take(160),
                    "appName" to appName.take(100),
                    "mode" to mode.name,
                    "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(0, 1440).toLong(),
                    "weeklyLimitMinutes" to weeklyLimitMinutes.coerceIn(0, 10080).toLong(),
                    "enabled" to enabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        logProtectionEventInternal(uid, appName.take(100), mode.name, if (enabled) "BLOCKED" else "UNBLOCKED")
        ref.path
    }

    suspend fun removeBlockedApp(docId: String): Result<Unit> =
        runMutation(OperationType.DELETE) {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("blocked_apps").document(docId)
            ref.delete().await()
            ref.path
        }

    // --- FOCUS SESSIONS ---
    fun observeFocusSessions(userId: String): Flow<List<FocusSession>> = flow {
        val path = "users/$userId/focus_sessions"
        emitAll(
            db.collection("users").document(userId).collection("focus_sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap -> snap.toObjects(FocusSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    suspend fun recordFocusSession(mode: FocusModeType, plannedMinutes: Int, completedMinutes: Int, completed: Boolean, note: String?): Result<Unit> =
        runMutation(OperationType.CREATE) {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("focus_sessions").document()
            val payload = hashMapOf<String, Any?>(
                "userId" to uid,
                "mode" to mode.name,
                "plannedMinutes" to plannedMinutes.coerceIn(1, 720).toLong(),
                "completedMinutes" to completedMinutes.coerceIn(0, 720).toLong(),
                "completed" to completed,
                "note" to note?.trim()?.take(200)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            ref.path
        }

    // --- HABITS ---
    fun observeHabits(userId: String): Flow<List<Habit>> = flow {
        val path = "users/$userId/habits"
        emitAll(
            db.collection("users").document(userId).collection("habits")
                .snapshots()
                .map { snap -> snap.toObjects(Habit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    suspend fun addHabit(title: String, category: HabitCategory, targetPerDay: Int): Result<Unit> =
        runMutation(OperationType.CREATE) {
            val uid = requireUserId()
            val clean = title.trim().take(100)
            require(clean.isNotEmpty()) { "Habit title cannot be empty" }
            val ref = db.collection("users").document(uid).collection("habits").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to clean,
                    "category" to category.name,
                    "targetPerDay" to targetPerDay.coerceIn(1, 20).toLong(),
                    "streak" to 0L,
                    "completedDates" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            ref.path
        }

    suspend fun toggleHabitToday(habit: Habit, todayKey: String): Result<Unit> =
        runMutation(OperationType.UPDATE) {
            val uid = requireUserId()
            val current = habit.completedDates.toMutableList()
            val nextStreak: Long
            if (current.contains(todayKey)) {
                current.remove(todayKey)
                nextStreak = (habit.streak - 1L).coerceAtLeast(0L)
            } else {
                current.add(todayKey)
                nextStreak = habit.streak + 1L
            }
            val bounded = current.distinct().takeLast(120)
            val ref = db.collection("users").document(uid).collection("habits").document(habit.id)
            ref.update(
                mapOf(
                    "completedDates" to bounded,
                    "streak" to nextStreak,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            ref.path
        }

    suspend fun deleteHabit(habitId: String): Result<Unit> =
        runMutation(OperationType.DELETE) {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("habits").document(habitId)
            ref.delete().await()
            ref.path
        }

    // --- LOCKDOWN SCHEDULES ---
    fun observeLockdownSchedules(userId: String): Flow<List<LockdownSchedule>> = flow {
        val path = "users/$userId/lockdown_schedules"
        emitAll(
            db.collection("users").document(userId).collection("lockdown_schedules")
                .snapshots()
                .map { snap -> snap.toObjects(LockdownSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    suspend fun addLockdownSchedule(
        label: String,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        activeDays: List<Int>
    ): Result<Unit> = runMutation(OperationType.CREATE) {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid).collection("lockdown_schedules").document()
        ref.set(
            mapOf(
                "userId" to uid,
                "label" to label.trim().ifBlank { "Device Lockdown" }.take(80),
                "startHour" to startHour.coerceIn(0, 23).toLong(),
                "startMinute" to startMinute.coerceIn(0, 59).toLong(),
                "endHour" to endHour.coerceIn(0, 23).toLong(),
                "endMinute" to endMinute.coerceIn(0, 59).toLong(),
                "activeDays" to activeDays.distinct().take(7).map { it.toLong() },
                "enabled" to true,
                "paused" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.path
    }

    suspend fun updateLockdownScheduleToggle(scheduleId: String, enabled: Boolean, paused: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE) {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("lockdown_schedules").document(scheduleId)
            ref.update(
                mapOf(
                    "enabled" to enabled,
                    "paused" to paused,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            ref.path
        }

    suspend fun deleteLockdownSchedule(scheduleId: String): Result<Unit> =
        runMutation(OperationType.DELETE) {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("lockdown_schedules").document(scheduleId)
            ref.delete().await()
            ref.path
        }

    // --- FAVORITE HADITHS ---
    fun observeFavoriteHadiths(userId: String): Flow<List<FavoriteHadith>> = flow {
        val path = "users/$userId/favorite_hadiths"
        emitAll(
            db.collection("users").document(userId).collection("favorite_hadiths")
                .snapshots()
                .map { snap -> snap.toObjects(FavoriteHadith::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    suspend fun toggleFavoriteHadith(item: HadithItem, currentlyFav: Boolean): Result<Unit> =
        runMutation(OperationType.WRITE) {
            val uid = requireUserId()
            val safeId = item.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(80)
            val ref = db.collection("users").document(uid).collection("favorite_hadiths").document(safeId)
            if (currentlyFav) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "hadithKey" to safeId,
                        "collectionName" to item.collectionName.take(100),
                        "hadithNumber" to item.hadithNumber.take(40),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            ref.path
        }

    // --- PROTECTION LOGS ---
    fun observeProtectionLogs(userId: String): Flow<List<ProtectionLog>> = flow {
        val path = "users/$userId/protection_logs"
        emitAll(
            db.collection("users").document(userId).collection("protection_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap -> snap.toObjects(ProtectionLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    suspend fun logProtectionEvent(target: String, category: String, action: String): Result<Unit> =
        runMutation(OperationType.CREATE) {
            val uid = requireUserId()
            logProtectionEventInternal(uid, target, category, action)
            "users/$uid/protection_logs"
        }

    private suspend fun logProtectionEventInternal(uid: String, target: String, category: String, action: String) {
        val safeAction = if (action in listOf("BLOCKED", "UNBLOCKED", "LOCKDOWN_START", "LOCKDOWN_END", "TAMPER_ALERT")) action else "BLOCKED"
        db.collection("users").document(uid).collection("protection_logs").document().set(
            mapOf(
                "userId" to uid,
                "target" to target.take(200).ifBlank { "System" },
                "category" to category.take(60).ifBlank { "GENERAL" },
                "action" to safeAction,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- PARENTAL CONTROL LINKS ---
    fun observeFamilyLinks(userId: String): Flow<List<FamilyLink>> = flow {
        val path = "family_links"
        emitAll(
            db.collection("family_links")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { snap -> snap.toObjects(FamilyLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    suspend fun createFamilyLink(childLabel: String, dailyLimitMinutes: Int): Result<String> =
        try {
            val uid = requireUserId()
            val code = "NR" + Random.nextInt(1000, 9999)
            val ref = db.collection("family_links").document()
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "childLabel" to childLabel.trim().ifBlank { "Child Device" }.take(80),
                    "inviteCode" to code,
                    "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(30, 960).toLong(),
                    "remoteBlockedSites" to emptyList<String>(),
                    "remoteBlockedApps" to emptyList<String>(),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "family_links")
            Result.failure(e)
        }

    suspend fun updateFamilyLink(linkId: String, status: String, limitMinutes: Int): Result<Unit> =
        runMutation(OperationType.UPDATE) {
            val ref = db.collection("family_links").document(linkId)
            ref.update(
                mapOf(
                    "status" to status,
                    "dailyLimitMinutes" to limitMinutes.coerceIn(30, 960).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            ref.path
        }

    suspend fun deleteFamilyLink(linkId: String): Result<Unit> =
        runMutation(OperationType.DELETE) {
            val ref = db.collection("family_links").document(linkId)
            ref.delete().await()
            ref.path
        }

    // --- ACCOUNTABILITY PARTNER LINKS ---
    fun observePartnerLinks(userId: String): Flow<List<PartnerLink>> = flow {
        val path = "partner_links"
        emitAll(
            db.collection("partner_links")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { snap -> snap.toObjects(PartnerLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    suspend fun createPartnerLink(partnerLabel: String, shareFocus: Boolean, shareHabits: Boolean, shareScreenTime: Boolean): Result<String> =
        try {
            val uid = requireUserId()
            val code = "AP" + Random.nextInt(1000, 9999)
            val ref = db.collection("partner_links").document()
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "partnerLabel" to partnerLabel.trim().ifBlank { "Partner" }.take(80),
                    "inviteCode" to code,
                    "shareFocus" to shareFocus,
                    "shareHabits" to shareHabits,
                    "shareScreenTime" to shareScreenTime,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "partner_links")
            Result.failure(e)
        }

    suspend fun updatePartnerSharing(linkId: String, shareFocus: Boolean, shareHabits: Boolean, shareScreenTime: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE) {
            val ref = db.collection("partner_links").document(linkId)
            ref.update(
                mapOf(
                    "shareFocus" to shareFocus,
                    "shareHabits" to shareHabits,
                    "shareScreenTime" to shareScreenTime,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            ref.path
        }

    suspend fun deletePartnerLink(linkId: String): Result<Unit> =
        runMutation(OperationType.DELETE) {
            val ref = db.collection("partner_links").document(linkId)
            ref.delete().await()
            ref.path
        }

    // --- CLOUD HADITHS, ANNOUNCEMENTS, APP CONFIG ---
    fun observePublishedHadiths(userId: String): Flow<List<HadithItem>> = flow {
        val path = "hadiths"
        emitAll(
            db.collection("hadiths")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap -> snap.toObjects(HadithItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    fun observeAnnouncements(userId: String): Flow<List<Announcement>> = flow {
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap -> snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    fun observeAppConfig(userId: String): Flow<AppConfig?> = flow {
        val path = "app_config/developer_profile"
        emitAll(
            db.collection("app_config").document("developer_profile")
                .snapshots()
                .map { snap -> snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(userId, path, OperationType.GET)
        )
    }

    // --- SUPER ADMIN OPERATIONS (Strictly guarded by Firestore rules isAdmin()) ---
    suspend fun adminFetchAllUsers(): Result<List<UserProfile>> = try {
        val snaps = db.collection("users").limit(100).get().await()
        Result.success(snaps.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "users")
        Result.failure(e)
    }

    suspend fun adminSetUserSuspended(targetUid: String, suspended: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE) {
            val ref = db.collection("users").document(targetUid)
            ref.update(mapOf("suspended" to suspended, "updatedAt" to FieldValue.serverTimestamp())).await()
            ref.path
        }

    suspend fun adminPublishHadith(item: HadithItem): Result<Unit> =
        runMutation(OperationType.CREATE) {
            val ref = db.collection("hadiths").document()
            val payload = hashMapOf<String, Any?>(
                "arabicText" to item.arabicText.trim().take(2000),
                "bengaliPronunciation" to item.bengaliPronunciation.trim().take(2000),
                "bengaliTranslation" to item.bengaliTranslation.trim().take(2000),
                "bengaliSimpleMeaning" to item.bengaliSimpleMeaning.trim().take(2000),
                "englishTranslation" to item.englishTranslation?.trim()?.take(2000)?.ifEmpty { null },
                "collectionName" to item.collectionName.trim().take(120),
                "hadithNumber" to item.hadithNumber.trim().take(40),
                "authenticity" to item.authenticity.trim().take(60),
                "sourceReference" to item.sourceReference.trim().take(200),
                "category" to item.category.trim().take(60),
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            ref.path
        }

    suspend fun adminPublishAnnouncement(titleBn: String, titleEn: String, bodyBn: String, bodyEn: String, category: String): Result<Unit> =
        runMutation(OperationType.CREATE) {
            val ref = db.collection("announcements").document()
            ref.set(
                mapOf(
                    "titleBn" to titleBn.trim().take(140),
                    "titleEn" to titleEn.trim().ifBlank { titleBn.trim() }.take(140),
                    "bodyBn" to bodyBn.trim().take(1000),
                    "bodyEn" to bodyEn.trim().ifBlank { bodyBn.trim() }.take(1000),
                    "category" to if (category in listOf("HADITH", "REMINDER", "ANNOUNCEMENT", "MAINTENANCE")) category else "ANNOUNCEMENT",
                    "published" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            ref.path
        }

    suspend fun adminUpdateDeveloperConfig(
        devName: String,
        devTitle: String,
        facebookUrl: String,
        bioBn: String,
        bioEn: String
    ): Result<Unit> = runMutation(OperationType.WRITE) {
        val ref = db.collection("app_config").document("developer_profile")
        ref.set(
            mapOf(
                "developerName" to devName.trim().take(100),
                "developerTitle" to devTitle.trim().take(120),
                "facebookUrl" to facebookUrl.trim().take(300),
                "developerBioBn" to bioBn.trim().take(1000),
                "developerBioEn" to bioEn.trim().take(1000),
                "appVersion" to APP_VERSION_NAME,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.path
    }

    suspend fun deleteAccountProfile(): Result<Unit> =
        runMutation(OperationType.DELETE) {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            ref.delete().await()
            ref.path
        }

    private suspend fun runMutation(op: OperationType, block: suspend () -> String): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, "firestore")
            Result.failure(e)
        }
}
