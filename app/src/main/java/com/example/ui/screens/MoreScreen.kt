package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.APP_VERSION_NAME
import com.example.data.Announcement
import com.example.data.AppConfig
import com.example.data.FamilyLink
import com.example.data.HadithItem
import com.example.data.LocalProtectionState
import com.example.data.PartnerLink
import com.example.data.UserProfile
import com.example.services.NotificationHelper
import com.example.services.SystemPermissionHelper
import com.example.ui.components.DeveloperCreditRow
import com.example.ui.components.GlossyCard
import com.example.ui.components.GlossyFeatureIcon
import com.example.ui.components.NoorLogoImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.NoorDanger
import com.example.ui.theme.NoorDeepPurple
import com.example.ui.theme.NoorLavender

@Composable
fun MoreScreen(
    isBn: Boolean,
    isSuperAdmin: Boolean,
    profile: UserProfile?,
    localPrefs: LocalProtectionState,
    familyLinks: List<FamilyLink>,
    partnerLinks: List<PartnerLink>,
    announcements: List<Announcement>,
    appConfig: AppConfig,
    adminUsers: List<UserProfile>,
    onThemeChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onToggleNotificationFlag: (String, Boolean) -> Unit,
    onCreateFamilyLink: (String, Int) -> Unit,
    onDeleteFamilyLink: (String) -> Unit,
    onCreatePartnerLink: (String, Boolean, Boolean, Boolean) -> Unit,
    onUpdatePartnerSharing: (PartnerLink, Boolean, Boolean, Boolean) -> Unit,
    onDeletePartnerLink: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onExportJson: () -> String,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onAdminLoadUsers: () -> Unit,
    onAdminToggleSuspend: (UserProfile) -> Unit,
    onAdminPublishHadith: (HadithItem) -> Unit,
    onAdminPublishAnnouncement: (String, String, String, String, String) -> Unit,
    onAdminUpdateDeveloper: (String, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = buildList {
        add(if (isBn) "সেটিংস" else "Settings")
        add(if (isBn) "প্যারেন্টাল" else "Parental")
        add(if (isBn) "পার্টনার" else "Partner")
        add(if (isBn) "নোটিফিকেশন" else "Alerts")
        add(if (isBn) "ডেভেলপার" else "About")
        if (isSuperAdmin) add(if (isBn) "অ্যাডমিন" else "Admin")
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("more_screen_list")
    ) {
        item {
            SectionHeader(
                title = if (isBn) "পরিবার, সেটিংস ও পরিচিতি" else "Family, Settings & About",
                subtitle = if (isBn) "অ্যাকাউন্ট, থিম, ভাষা, নোটিফিকেশন ও ডেভেলপার তথ্য" else "Account, theme, language, alerts, and official developer info"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = subTab == idx,
                        onClick = {
                            subTab = idx
                            if (isSuperAdmin && idx == tabs.lastIndex) onAdminLoadUsers()
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("more_tab_$idx")
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                // Settings
                item {
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlossyFeatureIcon(Icons.Rounded.Settings, "Settings", size = 38.dp)
                            Text(if (isBn) "থিম ও ভাষা" else "Theme & Language", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(if (isBn) "থিম নির্বাচন" else "Appearance", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("light" to (if (isBn) "লাইট" else "Light"), "dark" to (if (isBn) "ডার্ক" else "Dark"), "system" to (if (isBn) "সিস্টেম" else "System")).forEach { (key, label) ->
                                FilterChip(
                                    selected = localPrefs.themeMode == key,
                                    onClick = { onThemeChange(key) },
                                    label = { Text(label) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(if (isBn) "ভাষা নির্বাচন" else "Language", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilterChip(
                                selected = localPrefs.language == "bn",
                                onClick = { onLanguageChange("bn") },
                                label = { Text("বাংলা (Primary)") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = localPrefs.language == "en",
                                onClick = { onLanguageChange("en") },
                                label = { Text("English") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item {
                    var nameInput by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
                    GlossyCard {
                        Text(if (isBn) "প্রোফাইল ও অ্যাকাউন্ট" else "Profile & Account", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(profile?.email ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text(if (isBn) "প্রদর্শিত নাম" else "Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { onUpdateDisplayName(nameInput) }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (isBn) "প্রোফাইল সেভ করুন" else "Save Profile")
                        }
                    }
                }

                item {
                    GlossyCard {
                        Text(if (isBn) "ডেটা এক্সপোর্ট ও নিরাপত্তা" else "Data Export & Account Security", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val json = onExportJson()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(intent, "Export NOOR Data"))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "ডেটা JSON এক্সপোর্ট করুন" else "Export My Data (JSON)")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onSignOut,
                            colors = ButtonDefaults.buttonColors(containerColor = NoorLavender, contentColor = NoorDeepPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "লগআউট করুন" else "Sign Out", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = onDeleteAccount,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = NoorDanger)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "অ্যাকাউন্ট ডেটা মুছুন" else "Delete Account Data", color = NoorDanger)
                        }
                    }
                }
            }

            1 -> {
                // Parental Control
                item {
                    var childLabel by remember { mutableStateOf("") }
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlossyFeatureIcon(Icons.Rounded.FamilyRestroom, "Parental", size = 38.dp)
                            Text(if (isBn) "প্যারেন্টাল কন্ট্রোল ও ডিভাইস লিংক" else "Parental Control & Device Linking", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = childLabel,
                            onValueChange = { childLabel = it },
                            label = { Text(if (isBn) "সন্তানের ডিভাইসের নাম" else "Child device label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (childLabel.isNotBlank()) {
                                    onCreateFamilyLink(childLabel, 120)
                                    childLabel = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "লিংক কোড তৈরি করুন" else "Generate Child Link Code")
                        }
                    }
                }
                items(familyLinks, key = { it.id }) { link ->
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(link.childLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Invite Code: ${link.inviteCode} • Limit ${link.dailyLimitMinutes}m", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            StatusPill(label = link.status, active = link.status == "ACTIVE")
                            IconButton(onClick = { onDeleteFamilyLink(link.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove link", tint = NoorDanger)
                            }
                        }
                    }
                }
            }

            2 -> {
                // Accountability Partner
                item {
                    var label by remember { mutableStateOf("") }
                    var shareFocus by remember { mutableStateOf(true) }
                    var shareHabits by remember { mutableStateOf(true) }
                    var shareScreen by remember { mutableStateOf(false) }

                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlossyFeatureIcon(Icons.Rounded.Group, "Partner", size = 38.dp)
                            Text(if (isBn) "অ্যাকাউন্টিবিলিটি পার্টনার" else "Accountability Partner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = label,
                            onValueChange = { label = it },
                            label = { Text(if (isBn) "পার্টনারের নাম" else "Partner Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(if (isBn) "ফোকাস অগ্রগতি শেয়ার" else "Share Focus progress")
                            Switch(checked = shareFocus, onCheckedChange = { shareFocus = it })
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(if (isBn) "অভ্যাস স্ট্রিক শেয়ার" else "Share Habit streaks")
                            Switch(checked = shareHabits, onCheckedChange = { shareHabits = it })
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(if (isBn) "স্ক্রিন টাইম শেয়ার" else "Share Screen time")
                            Switch(checked = shareScreen, onCheckedChange = { shareScreen = it })
                        }
                        Button(
                            onClick = {
                                if (label.isNotBlank()) {
                                    onCreatePartnerLink(label, shareFocus, shareHabits, shareScreen)
                                    label = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isBn) "আমন্ত্রণ কোড তৈরি করুন" else "Create Partner Invite")
                        }
                    }
                }
                items(partnerLinks, key = { it.id }) { p ->
                    GlossyCard {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.partnerLabel, fontWeight = FontWeight.Bold)
                                    Text("Code: ${p.inviteCode}", color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onDeletePartnerLink(p.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove partner", tint = NoorDanger)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = p.shareFocus, onClick = { onUpdatePartnerSharing(p, !p.shareFocus, p.shareHabits, p.shareScreenTime) }, label = { Text("Focus") })
                                FilterChip(selected = p.shareHabits, onClick = { onUpdatePartnerSharing(p, p.shareFocus, !p.shareHabits, p.shareScreenTime) }, label = { Text("Habits") })
                                FilterChip(selected = p.shareScreenTime, onClick = { onUpdatePartnerSharing(p, p.shareFocus, p.shareHabits, !p.shareScreenTime) }, label = { Text("Screen") })
                            }
                        }
                    }
                }
            }

            3 -> {
                // Notification Center
                item {
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlossyFeatureIcon(Icons.Rounded.NotificationsActive, "Notifications", size = 38.dp)
                            Text(if (isBn) "নোটিফিকেশন সেন্টার" else "Notification Center", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = onRequestNotificationPermission, modifier = Modifier.weight(1f)) {
                                Text(if (isBn) "অনুমতি দিন" else "Permission")
                            }
                            Button(
                                onClick = {
                                    NotificationHelper.showNotification(
                                        context,
                                        7001,
                                        if (isBn) "NOOR দৈনিক রিমাইন্ডার" else "NOOR Daily Reminder",
                                        if (isBn) "আপনার ডিজিটাল জীবন ও সময়কে সুন্দর কাজে ব্যয় করুন।" else "Protect your focus and spend your time beneficially."
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isBn) "টেস্ট নোটিফিকেশন" else "Test Alert")
                            }
                        }
                    }
                }
                val notifRows = listOf(
                    "daily_hadith" to (if (isBn) "দৈনিক হাদিস (বাংলা অর্থসহ)" else "Daily Hadith Alerts"),
                    "prayer_alerts" to (if (isBn) "নামাজের সময় অ্যালার্ট" else "Prayer Time Alerts"),
                    "focus_reminders" to (if (isBn) "ফোকাস রিমাইন্ডার" else "Focus Reminders"),
                    "lockdown_alerts" to (if (isBn) "লকডাউন শুরুর সতর্কতা" else "Lockdown Starting Alerts"),
                    "screen_time_alerts" to (if (isBn) "স্ক্রিন টাইম অ্যালার্ট" else "Screen Time Alerts"),
                    "habit_reminders" to (if (isBn) "অভ্যাস রিমাইন্ডার" else "Habit Reminders"),
                    "protection_alerts" to (if (isBn) "সুরক্ষা অ্যালার্ট" else "Protection Alerts"),
                    "daily_reports" to (if (isBn) "দৈনিক রিপোর্ট" else "Daily Progress Reports"),
                    "parental_alerts" to (if (isBn) "প্যারেন্টাল কন্ট্রোল অ্যালার্ট" else "Parental Control Alerts")
                )
                items(notifRows) { (key, label) ->
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(label, style = MaterialTheme.typography.titleMedium)
                            Switch(checked = localPrefs.notificationFlags[key] == true, onCheckedChange = { onToggleNotificationFlag(key, it) })
                        }
                    }
                }
                items(announcements, key = { it.id }) { a ->
                    GlossyCard {
                        Text(if (isBn) a.titleBn else a.titleEn, fontWeight = FontWeight.Bold)
                        Text(if (isBn) a.bodyBn else a.bodyEn, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            4 -> {
                // Dedicated Developer Information & About NOOR (Part 21.4)
                item {
                    GlossyCard(accentGradient = true) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            NoorLogoImage(size = 86.dp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("NOOR (نور)", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text("YOUR DIGITAL LIFE, PROTECTED.", style = MaterialTheme.typography.labelLarge, color = NoorLavender)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Version $APP_VERSION_NAME • 100% Free – No Subscription",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                item {
                    GlossyCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { SystemPermissionHelper.openExternalUrl(context, appConfig.facebookUrl) }
                                .testTag("about_developer_card")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.developer_zihad),
                                contentDescription = appConfig.developerName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, NoorLavender, CircleShape)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(appConfig.developerName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(appConfig.developerTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isBn) appConfig.developerBioBn.orEmpty() else appConfig.developerBioEn.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { SystemPermissionHelper.openExternalUrl(context, appConfig.facebookUrl) },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isBn) "অফিশিয়াল Facebook প্রোফাইল" else "Official Facebook Profile")
                            }
                        }
                    }
                }

                item {
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(if (isBn) "গোপনীয়তা নীতি ও সীমাবদ্ধতা" else "Privacy Policy & Android Disclosures", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isBn)
                                "• কোনো সাবস্ক্রিপশন, পেইড ফিচার বা বাধ্যতামূলক বিজ্ঞাপন নেই।\n• পাসওয়ার্ড, ব্যক্তিগত বার্তা বা কীস্ট্রোক কখনো সংগ্রহ করা হয় না।\n• Device Owner, Accessibility ও VPN সুবিধাগুলো Android OS অনুমতি সাপেক্ষে কাজ করে।\n• FCM পুশ নোটিফিকেশন ও আলাদা Web Admin পোর্টাল ক্লাউড কনসোলে কনফিগারযোগ্য।"
                            else
                                "• Zero subscriptions, zero trials, and zero mandatory ads.\n• Never collects passwords, private messages, or keystrokes.\n• Device Owner, Accessibility, and DNS VPN require explicit Android OS consent.\n• Cloud push (FCM) and standalone Web Admin hosting can be connected from the Firebase Console.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            else -> {
                // Super Admin Console (Strictly visible to verified zihad21523@gmail.com)
                if (isSuperAdmin) {
                    item {
                        GlossyCard(accentGradient = true) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlossyFeatureIcon(Icons.Rounded.AdminPanelSettings, "Super Admin", size = 40.dp)
                                Column {
                                    Text("Super Admin Console", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text("Owner: Mohammad Zihad • Users loaded: ${adminUsers.size}", style = MaterialTheme.typography.bodyMedium, color = NoorLavender)
                                }
                            }
                        }
                    }

                    // Manage Developer Profile (Part 21.5)
                    item {
                        var devName by remember(appConfig.developerName) { mutableStateOf(appConfig.developerName) }
                        var devTitle by remember(appConfig.developerTitle) { mutableStateOf(appConfig.developerTitle) }
                        var fbUrl by remember(appConfig.facebookUrl) { mutableStateOf(appConfig.facebookUrl) }
                        GlossyCard {
                            Text("Update Developer Profile", fontWeight = FontWeight.Bold)
                            OutlinedTextField(value = devName, onValueChange = { devName = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = devTitle, onValueChange = { devTitle = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = fbUrl, onValueChange = { fbUrl = it }, label = { Text("Facebook URL") }, modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    onAdminUpdateDeveloper(
                                        devName,
                                        devTitle,
                                        fbUrl,
                                        appConfig.developerBioBn.orEmpty(),
                                        appConfig.developerBioEn.orEmpty()
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Save Developer Profile") }
                        }
                    }

                    // Publish Announcement
                    item {
                        var tBn by remember { mutableStateOf("") }
                        var bBn by remember { mutableStateOf("") }
                        GlossyCard {
                            Text("Publish Islamic Reminder / Announcement", fontWeight = FontWeight.Bold)
                            OutlinedTextField(value = tBn, onValueChange = { tBn = it }, label = { Text("Title (বাংলা)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = bBn, onValueChange = { bBn = it }, label = { Text("Message (বাংলা)") }, modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    if (tBn.isNotBlank() && bBn.isNotBlank()) {
                                        onAdminPublishAnnouncement(tBn, tBn, bBn, bBn, "REMINDER")
                                        tBn = ""; bBn = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Publish Announcement") }
                        }
                    }

                    // Publish Verified Hadith
                    item {
                        var ar by remember { mutableStateOf("") }
                        var pr by remember { mutableStateOf("") }
                        var tr by remember { mutableStateOf("") }
                        var sm by remember { mutableStateOf("") }
                        var col by remember { mutableStateOf("Sahih al-Bukhari") }
                        var num by remember { mutableStateOf("") }
                        var src by remember { mutableStateOf("") }
                        GlossyCard {
                            Text("Add Verified Hadith (Source Required)", fontWeight = FontWeight.Bold)
                            OutlinedTextField(value = ar, onValueChange = { ar = it }, label = { Text("Arabic Text") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = pr, onValueChange = { pr = it }, label = { Text("Bengali Pronunciation") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = tr, onValueChange = { tr = it }, label = { Text("Bengali Translation") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = sm, onValueChange = { sm = it }, label = { Text("Simple Bengali Meaning") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = col, onValueChange = { col = it }, label = { Text("Collection Name") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = num, onValueChange = { num = it }, label = { Text("Hadith Number") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = src, onValueChange = { src = it }, label = { Text("Source Reference") }, modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    if (ar.isNotBlank() && tr.isNotBlank() && num.isNotBlank() && src.isNotBlank()) {
                                        onAdminPublishHadith(
                                            HadithItem(
                                                arabicText = ar,
                                                bengaliPronunciation = pr.ifBlank { tr },
                                                bengaliTranslation = tr,
                                                bengaliSimpleMeaning = sm.ifBlank { tr },
                                                collectionName = col,
                                                hadithNumber = num,
                                                authenticity = "Sahih (সহীহ)",
                                                sourceReference = src,
                                                category = "Reminder",
                                                published = true
                                            )
                                        )
                                        ar = ""; pr = ""; tr = ""; sm = ""; num = ""; src = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Publish Verified Hadith") }
                        }
                    }

                    // User List Management
                    items(adminUsers, key = { it.userId }) { u ->
                        GlossyCard {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, fontWeight = FontWeight.Bold)
                                    Text(u.email ?: u.userId.take(12), style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(onClick = { onAdminToggleSuspend(u) }) {
                                    Text(if (u.suspended) "Restore" else "Suspend")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            DeveloperCreditRow(
                developerName = appConfig.developerName,
                facebookUrl = appConfig.facebookUrl
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
