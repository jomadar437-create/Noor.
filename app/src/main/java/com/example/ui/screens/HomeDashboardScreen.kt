package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PublicOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Announcement
import com.example.data.AppConfig
import com.example.data.BlockedApp
import com.example.data.BlockedWebsite
import com.example.data.DailyPrayerSchedule
import com.example.data.Habit
import com.example.data.HadithItem
import com.example.data.LocalProtectionState
import com.example.data.UserProfile
import com.example.services.SystemPermissionsSnapshot
import com.example.ui.components.DeveloperCreditRow
import com.example.ui.components.GlossyCard
import com.example.ui.components.GlossyFeatureIcon
import com.example.ui.components.NoorBarChart
import com.example.ui.components.NoorLogoImage
import com.example.ui.components.NoorProgressRing
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.NoorArabicFont
import com.example.ui.theme.NoorDeepPurple
import com.example.ui.theme.NoorLavender
import com.example.ui.theme.NoorLightLavender
import com.example.ui.theme.NoorWhite
import com.example.viewmodel.FocusTimerState
import java.util.Calendar

@Composable
fun HomeDashboardScreen(
    isBn: Boolean,
    profile: UserProfile?,
    localPrefs: LocalProtectionState,
    permissions: SystemPermissionsSnapshot,
    screenTimeMinutes: Int,
    blockedWebsites: List<BlockedWebsite>,
    blockedApps: List<BlockedApp>,
    focusTimer: FocusTimerState,
    habits: List<Habit>,
    todayKey: String,
    dailyHadith: HadithItem,
    prayerSchedule: DailyPrayerSchedule,
    announcements: List<Announcement>,
    appConfig: AppConfig,
    onNavigateTab: (Int) -> Unit,
    onTriggerLockdown: () -> Unit,
    onToggleVpnRequest: () -> Unit
) {
    val activeWebBlocks = blockedWebsites.count { it.enabled }
    val activeAppBlocks = blockedApps.count { it.enabled }
    val completedHabits = habits.count { it.completedDates.contains(todayKey) }
    val habitRatio = if (habits.isEmpty()) 0f else completedHabits.toFloat() / habits.size.toFloat()
    val dailyLimit = (profile?.dailyScreenLimitMinutes ?: 240L).toInt().coerceAtLeast(30)
    val enabledSafeRules = localPrefs.safeInternetFlags.values.count { it }
    val enabledNotifs = localPrefs.notificationFlags.values.count { it }
    val dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    val weekLabels = if (isBn) listOf("রবি", "সোম", "মঙ্গ", "বুধ", "বৃহ", "শুক্র", "শনি")
    else listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val todayBarIdx = (dayOfWeek - 1).coerceIn(0, 6)
    val usageBars = List(7) { idx -> if (idx == todayBarIdx) screenTimeMinutes.toFloat().coerceAtLeast(if (permissions.usageStatsGranted) 2f else 0f) else 0f }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_dashboard_list")
    ) {
        // Brand & User Welcome Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                NoorLogoImage(size = 48.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "আসসালামু আলাইকুম," else "Assalamu Alaikum,",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = profile?.displayName?.ifBlank { "NOOR User" } ?: "NOOR User",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    label = if (permissions.vpnActive) {
                        if (isBn) "সুরক্ষিত" else "Protected"
                    } else {
                        if (isBn) "সেটআপ বাকি" else "Setup Ready"
                    },
                    active = permissions.vpnActive
                )
            }
        }

        // Hero Protection Card (Accent Purple Glossy)
        item {
            GlossyCard(accentGradient = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NOOR نور • ${profile?.protectionLevel ?: "MODERATE"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = NoorLavender,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (permissions.vpnActive) {
                                if (isBn) "নিরাপদ ইন্টারনেট সক্রিয়" else "Safe Browsing Active"
                            } else {
                                if (isBn) "সুরক্ষা চালু করতে প্রস্তুত" else "Ready to Activate Protection"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = NoorWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isBn)
                                "$enabledSafeRules টি ফিল্টার নিয়ম • $activeWebBlocks ওয়েবসাইট • $activeAppBlocks অ্যাপ ব্লক"
                            else
                                "$enabledSafeRules filter rules • $activeWebBlocks sites • $activeAppBlocks apps",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NoorLightLavender.copy(alpha = 0.88f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onToggleVpnRequest,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NoorLavender,
                                    contentColor = NoorDeepPurple
                                ),
                                modifier = Modifier.testTag("dashboard_vpn_button")
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (permissions.vpnActive) {
                                        if (isBn) "VPN বন্ধ" else "Stop VPN"
                                    } else {
                                        if (isBn) "VPN চালু" else "Start VPN"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = onTriggerLockdown,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White.copy(alpha = 0.16f),
                                    contentColor = NoorWhite
                                ),
                                modifier = Modifier.testTag("dashboard_lockdown_button")
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isBn) "লকডাউন" else "Lockdown")
                            }
                        }
                    }
                }
            }
        }

        // Next Prayer Countdown & Screen Time Row
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                GlossyCard(
                    onClick = { onNavigateTab(3) },
                    modifier = Modifier.weight(1f)
                ) {
                    GlossyFeatureIcon(Icons.Rounded.Mosque, "Prayer", size = 38.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isBn) "পরবর্তী নামাজ" else "Next Prayer",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isBn) prayerSchedule.nextPrayer.nameBn else prayerSchedule.nextPrayer.nameEn,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${prayerSchedule.nextPrayer.formatted()} • ${prayerSchedule.countdownText}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                GlossyCard(
                    onClick = { onNavigateTab(2) },
                    modifier = Modifier.weight(1f)
                ) {
                    GlossyFeatureIcon(Icons.Rounded.PhoneAndroid, "Screen Time", size = 38.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isBn) "আজকের স্ক্রিন টাইম" else "Screen Time Today",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (permissions.usageStatsGranted) {
                            "${screenTimeMinutes / 60}h ${screenTimeMinutes % 60}m"
                        } else {
                            if (isBn) "অনুমতি দিন" else "Grant Access"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isBn) "দৈনিক সীমা ${dailyLimit / 60} ঘণ্টা" else "Limit ${dailyLimit / 60}h / day",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Quick Actions 3D Glossy Grid
        item {
            SectionHeader(title = if (isBn) "দ্রুত কাজ" else "Quick Actions")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.PublicOff,
                    label = if (isBn) "ওয়েবসাইট" else "Websites",
                    value = "$activeWebBlocks",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(1) }
                )
                QuickActionTile(
                    icon = Icons.Rounded.Block,
                    label = if (isBn) "অ্যাপ ব্লক" else "Apps",
                    value = "$activeAppBlocks",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(1) }
                )
                QuickActionTile(
                    icon = Icons.Rounded.CenterFocusStrong,
                    label = if (isBn) "ফোকাস" else "Focus",
                    value = if (focusTimer.running) "${focusTimer.remainingSeconds / 60}m" else "${focusTimer.plannedMinutes}m",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(2) }
                )
                QuickActionTile(
                    icon = Icons.Rounded.NotificationsActive,
                    label = if (isBn) "অ্যালার্ট" else "Alerts",
                    value = "$enabledNotifs",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(4) }
                )
            }
        }

        // Habit Progress & Focus Status
        item {
            GlossyCard(onClick = { onNavigateTab(3) }) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NoorProgressRing(
                        progress = habitRatio,
                        size = 86.dp,
                        strokeWidth = 8.dp,
                        centerLabel = "${(habitRatio * 100).toInt()}%",
                        centerSubLabel = if (isBn) "অভ্যাস" else "Habits"
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "দৈনিক অভ্যাস ও আত্মনিয়ন্ত্রণ" else "Daily Habit Progress",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isBn) {
                                if (habits.isEmpty()) "আজকের প্রথম ভালো অভ্যাস যোগ করুন।"
                                else "$completedHabits / ${habits.size} টি অভ্যাস সম্পন্ন হয়েছে।"
                            } else {
                                if (habits.isEmpty()) "Create your first daily habit to begin tracking."
                                else "$completedHabits of ${habits.size} habits completed today."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (focusTimer.running) {
                                    if (isBn) "ফোকাস মোড চালু আছে" else "Focus session active"
                                } else {
                                    if (isBn) "ফোকাস মোড প্রস্তুত" else "Focus mode ready"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Daily Verified Hadith Preview Card
        item {
            GlossyCard(onClick = { onNavigateTab(3) }) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlossyFeatureIcon(Icons.Rounded.MenuBook, "Daily Hadith", size = 36.dp)
                        Column {
                            Text(
                                text = if (isBn) "আজকের সহীহ হাদিস" else "Daily Verified Hadith",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${dailyHadith.collectionName} • #${dailyHadith.hadithNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    StatusPill(label = dailyHadith.authenticity, active = true)
                }
                Spacer(modifier = Modifier.height(12.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = dailyHadith.arabicText,
                        fontFamily = NoorArabicFont,
                        fontSize = 20.sp,
                        lineHeight = 34.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = dailyHadith.bengaliPronunciation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dailyHadith.bengaliTranslation,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isBn) "সহজ অর্থ: ${dailyHadith.bengaliSimpleMeaning}" else "Meaning: ${dailyHadith.bengaliSimpleMeaning}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                )
            }
        }

        // Daily Usage Mini Report
        item {
            GlossyCard(onClick = { onNavigateTab(2) }) {
                Text(
                    text = if (isBn) "দৈনিক ব্যবহারের রিপোর্ট" else "Daily Usage Report",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (permissions.usageStatsGranted) {
                        if (isBn) "ডিভাইসের প্রকৃত UsageStats ডেটা প্রদর্শিত হচ্ছে" else "Showing real Android UsageStats telemetry"
                    } else {
                        if (isBn) "রিয়েল স্ক্রিন টাইম দেখতে Usage Access অনুমতি দিন" else "Grant Usage Access to display live screen time bars"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                NoorBarChart(
                    labels = weekLabels,
                    values = usageBars,
                    height = 110.dp,
                    highlightIndex = todayBarIdx
                )
            }
        }

        // Latest Announcement / Notification Summary
        if (announcements.isNotEmpty()) {
            val latest = announcements.first()
            item {
                GlossyCard(onClick = { onNavigateTab(4) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                text = if (isBn) latest.titleBn else latest.titleEn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isBn) latest.bodyBn else latest.bodyEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Mandatory subtle clickable Developer Credit at the bottom of the main interface
        item {
            Spacer(modifier = Modifier.height(6.dp))
            DeveloperCreditRow(
                developerName = appConfig.developerName,
                facebookUrl = appConfig.facebookUrl
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlossyCard(
        onClick = onClick,
        modifier = modifier.padding(0.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            GlossyFeatureIcon(icon = icon, contentDescription = label, size = 36.dp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
