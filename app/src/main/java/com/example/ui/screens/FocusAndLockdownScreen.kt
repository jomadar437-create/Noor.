package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppUsageEntry
import com.example.data.FocusModeType
import com.example.data.FocusSession
import com.example.data.LocalProtectionState
import com.example.data.LockdownSchedule
import com.example.data.UserProfile
import com.example.services.SystemPermissionHelper
import com.example.services.SystemPermissionsSnapshot
import com.example.ui.components.GlossyCard
import com.example.ui.components.GlossyFeatureIcon
import com.example.ui.components.NoorBarChart
import com.example.ui.components.NoorProgressRing
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.NoorDeepPurple
import com.example.ui.theme.NoorLavender
import com.example.viewmodel.FocusTimerState
import java.util.Calendar

@Composable
fun FocusAndLockdownScreen(
    isBn: Boolean,
    profile: UserProfile?,
    localPrefs: LocalProtectionState,
    permissions: SystemPermissionsSnapshot,
    focusTimer: FocusTimerState,
    focusSessions: List<FocusSession>,
    screenTimeMinutes: Int,
    appUsageList: List<AppUsageEntry>,
    lockdownSchedules: List<LockdownSchedule>,
    onSelectFocusMode: (FocusModeType, Int) -> Unit,
    onToggleFocusTimer: () -> Unit,
    onResetFocusTimer: () -> Unit,
    onToggleAlertThreshold: (Int, Boolean) -> Unit,
    onUpdateGoals: (Int, Int) -> Unit,
    onAddLockdownSchedule: (String, Int, Int, Int, Int, List<Int>) -> Unit,
    onToggleLockdownSchedule: (LockdownSchedule, Boolean, Boolean) -> Unit,
    onDeleteLockdownSchedule: (String) -> Unit,
    onTriggerManualLockdown: () -> Unit
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = if (isBn) listOf("ফোকাস সেন্টার", "স্ক্রিন টাইম", "ডিভাইস লকডাউন")
    else listOf("Focus Center", "Screen Time", "Device Lockdown")

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("focus_screen_list")
    ) {
        item {
            SectionHeader(
                title = if (isBn) "ফোকাস, স্ক্রিন টাইম ও লকডাউন" else "Focus, Screen Time & Lockdown",
                subtitle = if (isBn) "পড়াশোনা ও কাজের মনোযোগ এবং স্বয়ংক্রিয় ফোন সীমাবদ্ধতা" else "Concentrate deeper and schedule Device Lockdown"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = subTab == idx,
                        onClick = { subTab = idx },
                        label = { Text(label) },
                        modifier = Modifier.testTag("focus_tab_$idx")
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                // Focus Center
                item {
                    var customMin by remember { mutableStateOf(focusTimer.plannedMinutes.toFloat()) }
                    val progress = 1f - (focusTimer.remainingSeconds.toFloat() / (focusTimer.plannedMinutes * 60f).coerceAtLeast(1f))
                    val mm = focusTimer.remainingSeconds / 60
                    val ss = focusTimer.remainingSeconds % 60
                    val timeText = String.format("%02d:%02d", mm, ss)

                    GlossyCard(accentGradient = true) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                FocusModeType.entries.forEach { m ->
                                    FilterChip(
                                        selected = focusTimer.mode == m,
                                        onClick = {
                                            customMin = m.defaultMinutes.toFloat()
                                            onSelectFocusMode(m, m.defaultMinutes)
                                        },
                                        label = { Text(m.name) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            NoorProgressRing(
                                progress = progress,
                                size = 164.dp,
                                strokeWidth = 12.dp,
                                centerLabel = timeText,
                                centerSubLabel = focusTimer.mode.name
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            if (!focusTimer.running) {
                                Text(
                                    text = if (isBn) "সময়কাল: ${customMin.toInt()} মিনিট" else "Duration: ${customMin.toInt()} min",
                                    color = NoorLavender,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Slider(
                                    value = customMin,
                                    onValueChange = {
                                        customMin = it
                                        onSelectFocusMode(focusTimer.mode, it.toInt())
                                    },
                                    valueRange = 5f..120f,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onToggleFocusTimer,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NoorLavender, contentColor = NoorDeepPurple),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("focus_start_pause_button")
                                ) {
                                    Icon(if (focusTimer.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (focusTimer.running) (if (isBn) "বিরতি" else "Pause") else (if (isBn) "শুরু করুন" else "Start Focus"),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = onResetFocusTimer,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.height(50.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", tint = NoorLavender)
                                }
                            }
                        }
                    }
                }

                item {
                    val totalFocusMin = focusSessions.sumOf { it.completedMinutes.toInt() }
                    val goalMin = (profile?.dailyFocusGoalMinutes ?: 120L).toInt()
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GlossyFeatureIcon(Icons.Rounded.Timer, "Focus stats", size = 40.dp)
                            Column {
                                Text(
                                    text = if (isBn) "মোট সম্পন্ন ফোকাস: $totalFocusMin মিনিট" else "Total Focus Logged: $totalFocusMin min",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isBn) "দৈনিক লক্ষ্য: $goalMin মিনিট • ${focusSessions.size} টি সেশন" else "Daily Goal: $goalMin min • ${focusSessions.size} sessions",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(focusSessions.take(8), key = { it.id }) { session ->
                    GlossyCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(session.mode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("${session.completedMinutes}/${session.plannedMinutes} min", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                label = if (session.completed) (if (isBn) "সম্পন্ন" else "Completed") else (if (isBn) "আংশিক" else "Partial"),
                                active = session.completed
                            )
                        }
                    }
                }
            }

            1 -> {
                // Screen Time Tracker
                item {
                    val limitMin = (profile?.dailyScreenLimitMinutes ?: 240L).toInt()
                    val pct = ((screenTimeMinutes.toFloat() / limitMin.coerceAtLeast(1)) * 100f).toInt()
                    var selectedRange by remember { mutableIntStateOf(0) }

                    GlossyCard {
                        Text(
                            text = if (isBn) "আজকের স্ক্রিন টাইম" else "Today's Screen Time",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (!permissions.usageStatsGranted) {
                            Text(
                                text = if (isBn) "সঠিক দৈনিক, সাপ্তাহিক ও অ্যাপভিত্তিক ব্যবহার জানতে Android Usage Access অনুমতি দিন।" else "Grant Android Usage Access to measure real daily and app-wise screen time.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { SystemPermissionHelper.openUsageStatsSettings(context) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isBn) "Usage Access অনুমতি দিন" else "Grant Usage Access")
                            }
                        } else {
                            Text(
                                text = "${screenTimeMinutes / 60}h ${screenTimeMinutes % 60}m  ($pct% of ${limitMin / 60}h limit)",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    if (isBn) "দৈনিক" else "Daily",
                                    if (isBn) "সাপ্তাহিক" else "Weekly",
                                    if (isBn) "মাসিক" else "Monthly"
                                ).forEachIndexed { idx, lbl ->
                                    FilterChip(
                                        selected = selectedRange == idx,
                                        onClick = { selectedRange = idx },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            val labels = when (selectedRange) {
                                1 -> listOf("S", "M", "T", "W", "T", "F", "S")
                                2 -> listOf("W1", "W2", "W3", "W4")
                                else -> appUsageList.take(5).map { it.appName.take(6) }.ifEmpty { listOf("Today") }
                            }
                            val values = when (selectedRange) {
                                1 -> List(7) { i -> if (i == (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1)) screenTimeMinutes.toFloat() else 0f }
                                2 -> listOf(0f, 0f, 0f, screenTimeMinutes.toFloat())
                                else -> appUsageList.take(5).map { it.minutesToday.toFloat() }.ifEmpty { listOf(screenTimeMinutes.toFloat()) }
                            }
                            NoorBarChart(labels = labels, values = values, highlightIndex = values.indexOf(values.maxOrNull() ?: 0f))
                        }
                    }
                }

                // 50%, 80%, 90% Alert Controls
                item {
                    GlossyCard {
                        Text(
                            text = if (isBn) "স্ক্রিন টাইম সতর্কতা" else "Screen Time Limit Alerts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        listOf(
                            Triple(50, localPrefs.alert50, if (isBn) "৫০% ব্যবহার হলে সতর্ক করুন" else "Alert at 50% usage"),
                            Triple(80, localPrefs.alert80, if (isBn) "৮০% ব্যবহার হলে সতর্ক করুন" else "Alert at 80% usage"),
                            Triple(90, localPrefs.alert90, if (isBn) "৯০% ব্যবহার হলে সতর্ক করুন" else "Alert at 90% usage")
                        ).forEach { (pct, checked, label) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyLarge)
                                Switch(checked = checked, onCheckedChange = { onToggleAlertThreshold(pct, it) })
                            }
                        }
                    }
                }

                // Most used apps
                items(appUsageList) { app ->
                    GlossyCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.appName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(app.packageName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "${app.minutesToday}m",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            else -> {
                // Priority Feature: Device Lockdown
                item {
                    GlossyCard(accentGradient = true) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GlossyFeatureIcon(Icons.Rounded.Lock, "Device Lockdown", size = 46.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "ডিভাইস লকডাউন সিস্টেম" else "Device Lockdown System",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isBn)
                                        "ফোন চালু রেখেই সাধারণ অ্যাপ বন্ধ করুন। যেকোনো নম্বরে কল ও জরুরি কল সবসময় সচল থাকবে।"
                                    else
                                        "Keep phone ON while restricting apps. Full dial pad & calling stay enabled.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NoorLavender
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onTriggerManualLockdown,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NoorLavender, contentColor = NoorDeepPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("start_manual_lockdown_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isBn) "এখনই ম্যানুয়াল লকডাউন চালু করুন" else "Start Manual Lockdown Now", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Create Custom Schedule
                item {
                    var label by remember { mutableStateOf(if (isBn) "রাতের লকডাউন" else "Night Lockdown") }
                    var startHour by remember { mutableStateOf(22f) }
                    var endHour by remember { mutableStateOf(9f) }
                    var selectedDays by remember { mutableStateOf(setOf(1, 2, 3, 4, 5, 6, 7)) }
                    val dayLabels = if (isBn) listOf("সো", "ম", "বু", "বৃ", "শু", "শ", "র")
                    else listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")

                    GlossyCard {
                        Text(
                            text = if (isBn) "নতুন কাস্টম সময়সূচি যোগ করুন" else "Create Custom Lockdown Schedule",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = label,
                            onValueChange = { label = it },
                            label = { Text(if (isBn) "নাম (যেমন: পড়াশোনা / রাত)" else "Schedule Label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isBn) "শুরু: ${String.format("%02d:00", startHour.toInt())}" else "Start Time: ${String.format("%02d:00", startHour.toInt())}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(value = startHour, onValueChange = { startHour = it }, valueRange = 0f..23f)
                        Text(
                            text = if (isBn) "শেষ: ${String.format("%02d:00", endHour.toInt())}" else "End Time: ${String.format("%02d:00", endHour.toInt())}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(value = endHour, onValueChange = { endHour = it }, valueRange = 0f..23f)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            dayLabels.forEachIndexed { idx, dLabel ->
                                val dNum = idx + 1
                                FilterChip(
                                    selected = selectedDays.contains(dNum),
                                    onClick = {
                                        selectedDays = if (selectedDays.contains(dNum)) selectedDays - dNum else selectedDays + dNum
                                    },
                                    label = { Text(dLabel) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (selectedDays.isNotEmpty()) {
                                    onAddLockdownSchedule(label, startHour.toInt(), 0, endHour.toInt(), 0, selectedDays.sorted())
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_lockdown_schedule_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "সময়সূচি সংরক্ষণ করুন" else "Save Lockdown Schedule")
                        }
                    }
                }

                // Saved Schedules
                items(lockdownSchedules, key = { it.id }) { sch ->
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sch.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = String.format("%02d:%02d → %02d:%02d (%d days)", sch.startHour, sch.startMinute, sch.endHour, sch.endMinute, sch.activeDays.size),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Switch(
                                checked = sch.enabled && !sch.paused,
                                onCheckedChange = { onToggleLockdownSchedule(sch, it, !it) }
                            )
                            IconButton(onClick = { onDeleteLockdownSchedule(sch.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete schedule", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                // Technical Setup Transparency Card (Part 11.4)
                item {
                    GlossyCard {
                        Text(
                            text = if (isBn) "Android Device Owner / Kiosk তথ্য" else "Android Device Owner & Kiosk Setup",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isBn)
                                "স্ট্যাটাস: Device Owner = ${if (permissions.deviceOwnerActive) "সক্রিয়" else "নিষ্ক্রিয়"} • Device Admin = ${if (permissions.deviceAdminActive) "সক্রিয়" else "নিষ্ক্রিয়"}।\nসাধারণ Android ডিভাইসে কোনো অ্যাপ একা সব সিস্টেম বাইপাস পুরোপুরি বন্ধ করতে পারে না। কঠোর Kiosk/Dedicated Device মোডের জন্য আলাদা Device Owner প্রভিশনিং প্রয়োজন।"
                            else
                                "Status: Device Owner = ${permissions.deviceOwnerActive} • Device Admin = ${permissions.deviceAdminActive}.\nStandard personal Android apps cannot block every OS bypass method without Device Owner / Enterprise Dedicated Device privileges.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
