package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyPrayerSchedule
import com.example.data.FavoriteHadith
import com.example.data.Habit
import com.example.data.HabitCategory
import com.example.data.HadithItem
import com.example.data.LocalProtectionState
import com.example.data.PrayerMethod
import com.example.data.PrayerTimeCalculator
import com.example.services.NotificationHelper
import com.example.services.SystemPermissionHelper
import com.example.services.SystemPermissionsSnapshot
import com.example.ui.components.GlossyCard
import com.example.ui.components.GlossyFeatureIcon
import com.example.ui.components.NoorBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.NoorArabicFont
import com.example.ui.theme.NoorLavender
import com.example.ui.theme.NoorSuccess
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun IslamicScreen(
    isBn: Boolean,
    hadiths: List<HadithItem>,
    favorites: List<FavoriteHadith>,
    prayerSchedule: DailyPrayerSchedule,
    localPrefs: LocalProtectionState,
    permissions: SystemPermissionsSnapshot,
    habits: List<Habit>,
    todayKey: String,
    onToggleFavorite: (HadithItem) -> Unit,
    onSetPrayerPrefs: (String, String) -> Unit,
    onSetAutoSilent: (Boolean, Int) -> Unit,
    onAddHabit: (String, HabitCategory, Int) -> Unit,
    onToggleHabitToday: (Habit) -> Unit,
    onDeleteHabit: (String) -> Unit
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = if (isBn) listOf("সহীহ হাদিস", "নামাজের সময়", "অভ্যাস ট্র্যাকার")
    else listOf("Hadith", "Prayer Times", "Habit Tracker")

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("islamic_screen_list")
    ) {
        item {
            SectionHeader(
                title = if (isBn) "ইসলামিক ও আত্মউন্নয়ন কেন্দ্র" else "Islamic Lifestyle & Habits",
                subtitle = if (isBn) "সহীহ হাদিস (আরবি ও বাংলা অর্থসহ), নামাজের সময় ও দৈনিক অভ্যাস" else "Verified Hadith, live prayer times, and daily habit tracking"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = subTab == idx,
                        onClick = { subTab = idx },
                        label = { Text(label) },
                        modifier = Modifier.testTag("islamic_tab_$idx")
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                // Verified Hadith Library
                item {
                    var query by remember { mutableStateOf("") }
                    var selectedCategory by remember { mutableStateOf("ALL") }
                    val categories = listOf("ALL", "FAVORITES") + hadiths.map { it.category }.distinct()

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            label = { Text(if (isBn) "হাদিস খুঁজুন (বাংলা / আরবি / নম্বর)" else "Search Hadith (Bengali, Arabic, #)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }

                        val favSet = favorites.map { it.hadithKey }.toSet()
                        val filtered = hadiths.filter { item ->
                            val matchCat = when (selectedCategory) {
                                "ALL" -> true
                                "FAVORITES" -> favSet.contains(item.id)
                                else -> item.category == selectedCategory
                            }
                            val matchQ = query.isBlank() ||
                                item.bengaliTranslation.contains(query, true) ||
                                item.bengaliSimpleMeaning.contains(query, true) ||
                                item.arabicText.contains(query, true) ||
                                item.collectionName.contains(query, true) ||
                                item.hadithNumber.contains(query, true)
                            matchCat && matchQ
                        }

                        if (filtered.isEmpty()) {
                            GlossyCard {
                                Text(
                                    text = if (isBn) "এই বিভাগে কোনো হাদিস পাওয়া যায়নি।" else "No matching verified Hadith found.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        } else {
                            filtered.forEach { item ->
                                val isFav = favSet.contains(item.id)
                                GlossyCard {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                            GlossyFeatureIcon(Icons.Rounded.MenuBook, "Hadith", size = 34.dp)
                                            Column {
                                                Text(item.collectionName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text("হাদিস #${item.hadithNumber} • ${item.category}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        StatusPill(label = item.authenticity, active = true)
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    // RTL Arabic Text
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = item.arabicText,
                                            fontFamily = NoorArabicFont,
                                            fontSize = 22.sp,
                                            lineHeight = 38.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "উচ্চারণ: ${item.bengaliPronunciation}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "অনুবাদ: ${item.bengaliTranslation}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "সহজ অর্থ: ${item.bengaliSimpleMeaning}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "সূত্র: ${item.sourceReference}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.End,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        IconButton(onClick = { onToggleFavorite(item) }) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = "Favorite Hadith",
                                                tint = if (isFav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = {
                                            val shareText = "${item.arabicText}\n\nউচ্চারণ: ${item.bengaliPronunciation}\n\nঅনুবাদ: ${item.bengaliTranslation}\n\nসহজ অর্থ: ${item.bengaliSimpleMeaning}\n— ${item.collectionName}, হাদিস #${item.hadithNumber} (${item.authenticity})\n\nShared via NOOR (نور)"
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share Hadith"))
                                        }) {
                                            Icon(Icons.Rounded.Share, contentDescription = "Share Hadith", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }

            1 -> {
                // Prayer Times
                item {
                    GlossyCard(accentGradient = true) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = if (isBn) "পরবর্তী নামাজ • ${prayerSchedule.city.nameBn}" else "Next Prayer • ${prayerSchedule.city.nameEn}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NoorLavender
                                )
                                Text(
                                    text = if (isBn) prayerSchedule.nextPrayer.nameBn else prayerSchedule.nextPrayer.nameEn,
                                    style = MaterialTheme.typography.displayLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${prayerSchedule.nextPrayer.formatted()}  •  -${prayerSchedule.countdownText}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NoorLavender
                                )
                            }
                            GlossyFeatureIcon(Icons.Rounded.Mosque, "Mosque", size = 56.dp)
                        }
                    }
                }

                items(prayerSchedule.prayers) { entry ->
                    val isNext = entry.key == prayerSchedule.nextPrayer.key
                    GlossyCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (isBn) entry.nameBn else entry.nameEn,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (isNext) StatusPill(label = if (isBn) "পরবর্তী" else "Next", active = true)
                            }
                            Text(
                                text = entry.formatted(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item {
                    GlossyCard {
                        Text(
                            text = if (isBn) "শহর ও হিসাব পদ্ধতি নির্বাচন করুন" else "Location & Calculation Method",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            PrayerTimeCalculator.cities.forEach { city ->
                                FilterChip(
                                    selected = prayerSchedule.city.key == city.key,
                                    onClick = { onSetPrayerPrefs(city.key, prayerSchedule.method.name) },
                                    label = { Text(if (isBn) city.nameBn else city.nameEn) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            PrayerMethod.entries.forEach { m ->
                                FilterChip(
                                    selected = prayerSchedule.method == m,
                                    onClick = { onSetPrayerPrefs(prayerSchedule.city.key, m.name) },
                                    label = { Text(m.name) }
                                )
                            }
                        }
                    }
                }

                item {
                    var duration by remember(localPrefs.silentDurationMinutes) { mutableStateOf(localPrefs.silentDurationMinutes.toFloat()) }
                    GlossyCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isBn) "নামাজের সময় অটো সাইলেন্ট মোড" else "Auto Silent Mode during Prayer", fontWeight = FontWeight.SemiBold)
                            Switch(
                                checked = localPrefs.autoSilentPrayer,
                                onCheckedChange = { onSetAutoSilent(it, duration.toInt()) }
                            )
                        }
                        Text(
                            text = if (isBn) "সময়কাল: ${duration.toInt()} মিনিট" else "Silent Duration: ${duration.toInt()} min",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = duration,
                            onValueChange = {
                                duration = it
                                onSetAutoSilent(localPrefs.autoSilentPrayer, it.toInt())
                            },
                            valueRange = 5f..60f
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (!permissions.dndPolicyGranted) {
                                OutlinedButton(
                                    onClick = { SystemPermissionHelper.openDndSettings(context) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (isBn) "DND অনুমতি" else "DND Access")
                                }
                            }
                            Button(
                                onClick = {
                                    NotificationHelper.showNotification(
                                        context,
                                        6001,
                                        if (isBn) "নামাজের সময় হয়েছে (${prayerSchedule.nextPrayer.nameBn})" else "Prayer Alert (${prayerSchedule.nextPrayer.nameEn})",
                                        "${prayerSchedule.city.nameEn} • ${prayerSchedule.nextPrayer.formatted()}",
                                        isPrayer = true
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isBn) "টেস্ট অ্যালার্ট" else "Test Alert")
                            }
                        }
                    }
                }
            }

            else -> {
                // Habit Tracker
                item {
                    var title by remember { mutableStateOf("") }
                    var cat by remember { mutableStateOf(HabitCategory.ISLAMIC) }
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlossyFeatureIcon(Icons.Rounded.TrendingUp, "Habits", size = 38.dp)
                            Text(
                                text = if (isBn) "নতুন দৈনিক অভ্যাস তৈরি করুন" else "Create Daily Habit",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text(if (isBn) "অভ্যাসের নাম (যেমন: ফজর নামাজ / কুরআন তিলাওয়াত)" else "Habit name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("habit_title_input")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            HabitCategory.entries.forEach { c ->
                                FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.name) })
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    onAddHabit(title, cat, 1)
                                    title = ""
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_habit_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "অভ্যাস যুক্ত করুন" else "Add Habit")
                        }
                    }
                }

                // Weekly Progress Chart
                item {
                    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
                    val dayLabels = mutableListOf<String>()
                    val dayValues = mutableListOf<Float>()
                    for (offset in 6 downTo 0) {
                        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
                        val key = sdf.format(c.time)
                        dayLabels.add(SimpleDateFormat("EEE", Locale.US).format(c.time).take(2))
                        dayValues.add(habits.count { it.completedDates.contains(key) }.toFloat())
                    }
                    GlossyCard {
                        Text(
                            text = if (isBn) "সাপ্তাহিক ধারাবাহিকতা চার্ট" else "Weekly Habit Consistency",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        NoorBarChart(labels = dayLabels, values = dayValues, height = 110.dp, highlightIndex = 6)
                    }
                }

                items(habits, key = { it.id }) { habit ->
                    val doneToday = habit.completedDates.contains(todayKey)
                    GlossyCard(onClick = { onToggleHabitToday(habit) }) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            IconButton(onClick = { onToggleHabitToday(habit) }) {
                                Icon(
                                    imageVector = if (doneToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Toggle habit completion",
                                    tint = if (doneToday) NoorSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(habit.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${habit.category} • Streak: ${habit.streak} days",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onDeleteHabit(habit.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete habit", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}
