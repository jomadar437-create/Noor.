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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PublicOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppBlockMode
import com.example.data.BlockedApp
import com.example.data.BlockedWebsite
import com.example.data.InstalledAppInfo
import com.example.data.LocalProtectionState
import com.example.data.ProtectionLevel
import com.example.data.ProtectionLog
import com.example.data.WebsiteCategory
import com.example.services.SystemPermissionHelper
import com.example.services.SystemPermissionsSnapshot
import com.example.ui.components.GlossyCard
import com.example.ui.components.GlossyFeatureIcon
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.NoorDeepPurple
import com.example.ui.theme.NoorLavender

@Composable
fun ProtectionScreen(
    isBn: Boolean,
    protectionLevel: String,
    localPrefs: LocalProtectionState,
    permissions: SystemPermissionsSnapshot,
    blockedWebsites: List<BlockedWebsite>,
    blockedApps: List<BlockedApp>,
    installedApps: List<InstalledAppInfo>,
    protectionLogs: List<ProtectionLog>,
    onSetLevel: (ProtectionLevel) -> Unit,
    onToggleSafeFlag: (String, Boolean) -> Unit,
    onSetDnsPreset: (String, String) -> Unit,
    onToggleVpnRequest: () -> Unit,
    onAddWebsite: (String, WebsiteCategory, Boolean, String) -> Unit,
    onToggleWebsite: (BlockedWebsite, Boolean) -> Unit,
    onRemoveWebsite: (BlockedWebsite) -> Unit,
    onUpsertApp: (String, String, AppBlockMode, Int, Int, Boolean) -> Unit,
    onRemoveApp: (String) -> Unit,
    onToggleReelsFlag: (String, Boolean) -> Unit,
    onToggleTamperLock: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = if (isBn) listOf("নিরাপদ ইন্টারনেট", "ওয়েবসাইট ব্লকার", "অ্যাপ ব্লকার", "রিলস ও শর্টস", "ট্যাম্পার সুরক্ষা")
    else listOf("Safe Internet", "Websites", "Apps", "Reels & Shorts", "Tamper Lock")

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("protection_screen_list")
    ) {
        item {
            SectionHeader(
                title = if (isBn) "ডিজিটাল সুরক্ষা কেন্দ্র" else "Protection Center",
                subtitle = if (isBn) "নিরাপদ ব্রাউজিং, DNS, ওয়েবসাইট, অ্যাপ ও রিলস নিয়ন্ত্রণ" else "DNS filtering, websites, apps, Reels & tamper lock"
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
                        modifier = Modifier.testTag("protection_tab_$idx")
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                // Safe Internet Level + VPN + DNS + 15 Toggles
                item {
                    GlossyCard(accentGradient = true) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "স্থানীয় DNS VPN সুরক্ষা" else "Local DNS VPN Protection",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "DNS: ${localPrefs.customDns} • ${localPrefs.dnsPreset}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NoorLavender
                                )
                            }
                            StatusPill(
                                label = if (permissions.vpnActive) (if (isBn) "চালু" else "Active") else (if (isBn) "বন্ধ" else "Off"),
                                active = permissions.vpnActive
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onToggleVpnRequest,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NoorLavender, contentColor = NoorDeepPurple),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (permissions.vpnActive) (if (isBn) "VPN সুরক্ষা বন্ধ করুন" else "Stop VPN Protection")
                                else (if (isBn) "VPN সুরক্ষা চালু করুন" else "Activate DNS VPN Protection"),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item {
                    GlossyCard {
                        Text(
                            text = if (isBn) "সুরক্ষার মাত্রা নির্বাচন করুন" else "Protection Level",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ProtectionLevel.entries.forEach { level ->
                                FilterChip(
                                    selected = protectionLevel.equals(level.name, ignoreCase = true),
                                    onClick = { onSetLevel(level) },
                                    label = { Text(level.name) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (protectionLevel.uppercase()) {
                                "BASIC" -> if (isBn) "Basic: পরিচিত ম্যালওয়্যার, ফিশিং ও ঝুঁকিপূর্ণ ডোমেইন ব্লক করে।" else "Basic: Known malicious, phishing, and scam domains."
                                "STRONG" -> if (isBn) "Strong: সর্বোচ্চ উপলব্ধ ফিল্টার, নিরাপদ সার্চ ও বিজ্ঞাপন/ট্র্যাকার ব্লক।" else "Strong: Strongest filtering rules, SafeSearch & ad/tracker blocks."
                                else -> if (isBn) "Moderate: ক্ষতিকর ও অনুপযুক্ত ওয়েবসাইট ক্যাটাগরি ব্লক করে।" else "Moderate: Harmful and inappropriate website categories."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    var customIp by remember(localPrefs.customDns) { mutableStateOf(localPrefs.customDns) }
                    GlossyCard {
                        Text(
                            text = if (isBn) "কাস্টম DNS প্রোভাইডার" else "Custom DNS Provider",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf(
                                Triple("CLEANBROWSING_FAMILY", "CleanBrowsing", "185.228.168.168"),
                                Triple("CLOUDFLARE_FAMILY", "Cloudflare Family", "1.1.1.3"),
                                Triple("ADGUARD_FAMILY", "AdGuard Family", "94.140.14.15")
                            ).forEach { (key, title, ip) ->
                                FilterChip(
                                    selected = localPrefs.dnsPreset == key,
                                    onClick = { onSetDnsPreset(key, ip) },
                                    label = { Text(title) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customIp,
                                onValueChange = { customIp = it },
                                label = { Text(if (isBn) "কাস্টম DNS IP" else "Custom DNS IP") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onSetDnsPreset("CUSTOM", customIp.trim()) },
                                modifier = Modifier.height(52.dp)
                            ) {
                                Text(if (isBn) "সেভ" else "Save")
                            }
                        }
                    }
                }

                val safeItems = listOf(
                    Triple("adult", "অ্যাডাল্ট ওয়েবসাইট ব্লক", "Adult Website Blocking"),
                    Triple("porn", "পর্নোগ্রাফি ওয়েবসাইট ব্লক", "Pornography Website Blocking"),
                    Triple("gambling", "জুয়া ওয়েবসাইট ব্লক", "Gambling Website Blocking"),
                    Triple("dating", "ডেটিং সাইট ব্লক", "Dating Website Blocking"),
                    Triple("phishing", "ফিশিং সুরক্ষা", "Phishing Protection"),
                    Triple("malware", "ম্যালওয়্যার সুরক্ষা", "Malware Protection"),
                    Triple("scam", "স্ক্যাম ওয়েবসাইট সুরক্ষা", "Scam Website Protection"),
                    Triple("ads", "বিজ্ঞাপন ব্লকিং", "Ad Blocking"),
                    Triple("trackers", "ট্র্যাকার ব্লকিং", "Tracker Blocking"),
                    Triple("custom_dns", "কাস্টম DNS সুরক্ষা", "Custom DNS Protection"),
                    Triple("google_safe_search", "Google Safe Search", "Google Safe Search"),
                    Triple("bing_safe_search", "Bing Safe Search", "Bing Safe Search"),
                    Triple("youtube_restricted", "YouTube Restricted Mode", "YouTube Restricted Mode"),
                    Triple("wifi_protection", "Wi-Fi সুরক্ষা", "Wi-Fi Protection"),
                    Triple("mobile_data_protection", "মোবাইল ডেটা সুরক্ষা", "Mobile Data Protection")
                )
                items(safeItems) { (key, bn, en) ->
                    ToggleRuleCard(
                        title = if (isBn) bn else en,
                        checked = localPrefs.safeInternetFlags[key] == true,
                        onCheckedChange = { onToggleSafeFlag(key, it) }
                    )
                }
            }

            1 -> {
                // Website Blocker
                item {
                    var domain by remember { mutableStateOf("") }
                    var selectedCat by remember { mutableStateOf(WebsiteCategory.CUSTOM) }
                    var scheduled by remember { mutableStateOf(false) }
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlossyFeatureIcon(Icons.Rounded.PublicOff, "Website Blocker", size = 38.dp)
                            Text(
                                text = if (isBn) "নতুন ওয়েবসাইট ব্লক করুন" else "Add Website to Block List",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = domain,
                            onValueChange = { domain = it },
                            label = { Text(if (isBn) "ডোমেইন (যেমন: example.com)" else "Domain (e.g. example.com)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("website_domain_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            WebsiteCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = selectedCat == cat,
                                    onClick = { selectedCat = cat },
                                    label = { Text(cat.name) }
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isBn) "সময়সূচি অনুযায়ী ব্লক" else "Scheduled blocking")
                            Switch(checked = scheduled, onCheckedChange = { scheduled = it })
                        }
                        Button(
                            onClick = {
                                if (domain.isNotBlank()) {
                                    onAddWebsite(domain, selectedCat, scheduled, if (scheduled) "22:00 - 09:00" else "Always")
                                    domain = ""
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_website_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "তালিকায় যুক্ত করুন" else "Block Domain")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isBn)
                                "ব্রাউজার সীমাবদ্ধতা: DNS VPN বেশিরভাগ ব্রাউজার ও ইনকগনিটো মোডে কাজ করে, তবে বিল্ট-ইন Secure DNS/DoH চালু থাকলে তা বাইপাস হতে পারে।"
                            else
                                "Browser compatibility note: Local DNS VPN protects supported browsers including Incognito unless the browser overrides with private DoH.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                        )
                    }
                }

                items(blockedWebsites, key = { it.id }) { site ->
                    GlossyCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(site.domain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("${site.category} • ${site.scheduleLabel}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = site.enabled, onCheckedChange = { onToggleWebsite(site, it) })
                            IconButton(onClick = { onRemoveWebsite(site) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove website", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            2 -> {
                // App Blocker
                item {
                    if (!permissions.accessibilityEnabled) {
                        GlossyCard {
                            Text(
                                text = if (isBn) "Accessibility অনুমতি প্রয়োজন" else "Accessibility Service Required",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBn)
                                    "রিয়েল-টাইমে ব্লক করা অ্যাপ নিয়ন্ত্রণ করতে Android Accessibility অনুমতি চালু করুন। কোনো ব্যক্তিগত বার্তা বা পাসওয়ার্ড সংগ্রহ করা হয় না।"
                                else
                                    "Enable Accessibility Service to restrict blocked apps automatically. No messages or passwords are ever collected.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(onClick = { SystemPermissionHelper.openAccessibilitySettings(context) }) {
                                Text(if (isBn) "সেটিংস খুলুন" else "Open Accessibility Settings")
                            }
                        }
                    }
                }

                item {
                    var selectedMode by remember { mutableStateOf(AppBlockMode.ALWAYS) }
                    var searchQuery by remember { mutableStateOf("") }
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlossyFeatureIcon(Icons.Rounded.Block, "App Blocker", size = 38.dp)
                            Text(
                                text = if (isBn) "ব্লক মোড ও ইনস্টল করা অ্যাপ" else "Block Mode & Installed Apps",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            AppBlockMode.entries.forEach { m ->
                                FilterChip(
                                    selected = selectedMode == m,
                                    onClick = { selectedMode = m },
                                    label = { Text(m.name) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text(if (isBn) "অ্যাপ খুঁজুন" else "Search installed apps") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val candidates = installedApps
                            .filter { searchQuery.isBlank() || it.appName.contains(searchQuery, true) || it.packageName.contains(searchQuery, true) }
                            .take(15)
                        if (candidates.isEmpty()) {
                            Text(
                                text = if (isBn) "কোনো লঞ্চার অ্যাপ পাওয়া যায়নি বা অনুসন্ধানের সাথে মেলেনি।" else "No matching launcher apps found on this device.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            candidates.forEach { app ->
                                val existingRule = blockedApps.firstOrNull { it.packageName == app.packageName }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.appName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Text(app.packageName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = existingRule?.enabled == true,
                                        onCheckedChange = { enable ->
                                            onUpsertApp(app.packageName, app.appName, selectedMode, 30, 210, enable)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                items(blockedApps, key = { it.id }) { appRule ->
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(appRule.appName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("${appRule.mode} • Daily ${appRule.dailyLimitMinutes}m • Weekly ${appRule.weeklyLimitMinutes}m", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onRemoveApp(appRule.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove app rule", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            3 -> {
                // Reels & Shorts Blocker
                item {
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlossyFeatureIcon(Icons.Rounded.VideoLibrary, "Reels Blocker", size = 38.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "রিলস, শর্টস ও স্ট্যাটাস ব্লকার" else "Reels, Shorts & Status Blocker",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (permissions.accessibilityEnabled) (if (isBn) "Accessibility চালু আছে" else "Accessibility Active")
                                    else (if (isBn) "চালু করতে Accessibility অনুমতি প্রয়োজন" else "Requires Accessibility Service"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (!permissions.accessibilityEnabled) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { SystemPermissionHelper.openAccessibilitySettings(context) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isBn) "Accessibility সেটিংস খুলুন" else "Enable Accessibility Permission")
                            }
                        }
                    }
                }

                val reelsItems = listOf(
                    Triple("facebook_reels", "Facebook Reels", "Blocks short-form Reels feed inside Facebook"),
                    Triple("instagram_reels", "Instagram Reels", "Blocks Reels clips inside Instagram"),
                    Triple("youtube_shorts", "YouTube Shorts", "Blocks vertical Shorts feed inside YouTube"),
                    Triple("whatsapp_status", "WhatsApp Status", "Blocks Status playback viewer"),
                    Triple("tiktok", "TikTok", "Blocks full TikTok short-video app"),
                    Triple("telegram_search", "Telegram Search", "Restricts global search screen in Telegram")
                )
                items(reelsItems) { (key, title, desc) ->
                    ToggleRuleCard(
                        title = title,
                        subtitle = desc,
                        checked = localPrefs.reelsFlags[key] == true,
                        onCheckedChange = { onToggleReelsFlag(key, it) }
                    )
                }
            }

            else -> {
                // Uninstall & Tamper Protection
                item {
                    GlossyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlossyFeatureIcon(Icons.Rounded.AdminPanelSettings, "Tamper Protection", size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "আনইনস্টল ও ট্যাম্পার সুরক্ষা" else "Uninstall & Tamper Protection",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (permissions.deviceAdminActive) (if (isBn) "Device Admin সক্রিয়" else "Device Admin Active")
                                    else (if (isBn) "Device Admin নিষ্ক্রিয়" else "Device Admin Inactive"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isBn) "সুরক্ষা লক ও সতর্কতা" else "Protection Lock & Tamper Alert")
                            Switch(checked = localPrefs.tamperLockEnabled, onCheckedChange = onToggleTamperLock)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { SystemPermissionHelper.requestDeviceAdmin(context) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(if (isBn) "Android Device Admin সক্রিয় করুন" else "Enable Android Device Admin")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isBn)
                                "স্বচ্ছতা নোট: সাধারণ ব্যক্তিগত Android ফোনে সম্পূর্ণ আনইনস্টল প্রতিরোধ কেবল Device Owner / Enterprise প্রভিশনিংয়ের মাধ্যমেই সম্ভব। Device Admin একটি অতিরিক্ত সুরক্ষা স্তর যোগ করে।"
                            else
                                "Transparency note: Standard personal devices allow users to disable apps in System Settings unless provisioned as a Device Owner. Device Admin adds an extra protection lock layer.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }

                // Blocking & Protection History
                item {
                    SectionHeader(title = if (isBn) "সুরক্ষা ও ব্লক ইতিহাস" else "Protection History")
                }
                if (protectionLogs.isEmpty()) {
                    item {
                        GlossyCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(if (isBn) "এখনো কোনো ব্লক রেকর্ড নেই।" else "No protection events recorded yet.")
                            }
                        }
                    }
                } else {
                    items(protectionLogs.take(12), key = { it.id }) { log ->
                        GlossyCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.target, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                    Text(log.category, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(label = log.action, active = log.action != "TAMPER_ALERT")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRuleCard(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    GlossyCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(modifier = Modifier.size(8.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
