package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LocalPrefsStore
import com.example.data.LocalProtectionState
import com.example.data.NoorRepository
import com.example.services.NoorProtectionRuntime
import com.example.services.NoorVpnService
import com.example.services.NotificationHelper
import com.example.ui.components.NoorAmbientBackground
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FocusAndLockdownScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.IslamicScreen
import com.example.ui.screens.LockdownScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.ProtectionScreen
import com.example.ui.theme.NoorTheme
import com.example.viewmodel.NoorViewModel
import com.example.viewmodel.performSignOut
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import java.util.Calendar

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch(Dispatchers.IO) {
            NotificationHelper.ensureChannels(applicationContext)
        }
        setContent {
            val prefsStore = remember { LocalPrefsStore(applicationContext) }
            val localPrefs by prefsStore.stateFlow.collectAsState(initial = LocalProtectionState())
            NoorTheme(
                themeMode = localPrefs.themeMode,
                isBengali = localPrefs.language == "bn"
            ) {
                NoorAppRoot(prefsStore = prefsStore, localPrefs = localPrefs)
            }
        }
    }
}

@Composable
private fun NoorAppRoot(
    prefsStore: LocalPrefsStore,
    localPrefs: LocalProtectionState
) {
    val auth = Firebase.auth
    val scope = rememberCoroutineScope()
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(
            language = localPrefs.language,
            themeMode = localPrefs.themeMode,
            onLanguageChange = { lang -> scope.launch { prefsStore.setLanguage(lang) } },
            onThemeChange = { mode -> scope.launch { prefsStore.setThemeMode(mode) } },
            onAuthSuccess = {}
        )
    } else {
        key(user.uid) {
            val vm: NoorViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        NoorViewModel(
                            repository = NoorRepository(db),
                            prefsStore = LocalPrefsStore(app),
                            currentUserId = user.uid,
                            currentUserEmail = user.email,
                            currentUserDisplayName = user.displayName,
                            emailVerified = user.isEmailVerified
                        )
                    }
                }
            )
            NoorMainShell(viewModel = vm)
        }
    }
}

@Composable
private fun NoorMainShell(viewModel: NoorViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localPrefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val screenTime by viewModel.screenTimeTodayMinutes.collectAsStateWithLifecycle()
    val appUsage by viewModel.appUsageList.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val blockedWebsites by viewModel.blockedWebsites.collectAsStateWithLifecycle()
    val blockedApps by viewModel.blockedApps.collectAsStateWithLifecycle()
    val focusTimer by viewModel.focusTimer.collectAsStateWithLifecycle()
    val focusSessions by viewModel.focusSessions.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val lockdownSchedules by viewModel.lockdownSchedules.collectAsStateWithLifecycle()
    val hadiths by viewModel.allHadiths.collectAsStateWithLifecycle()
    val favoriteHadiths by viewModel.favoriteHadiths.collectAsStateWithLifecycle()
    val prayerSchedule by viewModel.prayerSchedule.collectAsStateWithLifecycle()
    val protectionLogs by viewModel.protectionLogs.collectAsStateWithLifecycle()
    val familyLinks by viewModel.familyLinks.collectAsStateWithLifecycle()
    val partnerLinks by viewModel.partnerLinks.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val showLockdownOverlay by viewModel.showLockdownOverlay.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
    val vpnActive by NoorProtectionRuntime.vpnActive.collectAsStateWithLifecycle()

    val isBn = localPrefs.language == "bn"
    var currentTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshSystemTelemetry(context) }

    val vpnLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val intent = Intent(context, NoorVpnService::class.java).apply {
                action = NoorVpnService.ACTION_START
                putExtra(NoorVpnService.EXTRA_DNS_IP, localPrefs.customDns)
            }
            context.startService(intent)
            viewModel.postToast(if (isBn) "DNS VPN সুরক্ষা চালু হয়েছে" else "DNS VPN protection started")
        }
    }

    val toggleVpn: () -> Unit = {
        if (vpnActive) {
            val stopIntent = Intent(context, NoorVpnService::class.java).apply {
                action = NoorVpnService.ACTION_STOP
            }
            context.startService(stopIntent)
            viewModel.postToast(if (isBn) "DNS VPN বন্ধ করা হয়েছে" else "DNS VPN stopped")
        } else {
            val prepare = VpnService.prepare(context)
            if (prepare != null) {
                vpnLauncher.launch(prepare)
            } else {
                val startIntent = Intent(context, NoorVpnService::class.java).apply {
                    action = NoorVpnService.ACTION_START
                    putExtra(NoorVpnService.EXTRA_DNS_IP, localPrefs.customDns)
                }
                context.startService(startIntent)
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(250L)
        viewModel.refreshSystemTelemetry(context)
    }

    DisposableEffect(Unit) {
        onDispose {}
    }

    LaunchedEffect(toastMsg) {
        toastMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    if (showLockdownOverlay) {
        LockdownScreen(
            isBn = isBn,
            onUnlock = { viewModel.setManualLockdown(false) }
        )
        return
    }

    val navLabels = listOf(
        if (isBn) "হোম" else "Home",
        if (isBn) "সুরক্ষা" else "Protect",
        if (isBn) "ফোকাস" else "Focus",
        if (isBn) "ইসলামিক" else "Islamic",
        if (isBn) "আরও" else "More"
    )
    val navIcons = listOf(
        Icons.Rounded.Home,
        Icons.Rounded.Shield,
        Icons.Rounded.Lock,
        Icons.Rounded.Mosque,
        Icons.Rounded.Apps
    )

    val dayIdx = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    val dailyHadith = hadiths[dayIdx % hadiths.size.coerceAtLeast(1)]
    val livePerms = permissions.copy(vpnActive = vpnActive)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        NoorAmbientBackground {
            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            modifier = Modifier.testTag("bottom_navigation_bar")
                        ) {
                            navLabels.forEachIndexed { idx, label ->
                                NavigationBarItem(
                                    selected = currentTab == idx,
                                    onClick = {
                                        currentTab = idx
                                        viewModel.refreshSystemTelemetry(context)
                                    },
                                    icon = { Icon(navIcons[idx], contentDescription = label) },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_item_$idx")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        ) {
                            navLabels.forEachIndexed { idx, label ->
                                NavigationRailItem(
                                    selected = currentTab == idx,
                                    onClick = { currentTab = idx },
                                    icon = { Icon(navIcons[idx], contentDescription = label) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            0 -> HomeDashboardScreen(
                                isBn = isBn,
                                profile = profile,
                                localPrefs = localPrefs,
                                permissions = livePerms,
                                screenTimeMinutes = screenTime,
                                blockedWebsites = blockedWebsites,
                                blockedApps = blockedApps,
                                focusTimer = focusTimer,
                                habits = habits,
                                todayKey = viewModel.todayKey(),
                                dailyHadith = dailyHadith,
                                prayerSchedule = prayerSchedule,
                                announcements = announcements,
                                appConfig = appConfig,
                                onNavigateTab = { currentTab = it },
                                onTriggerLockdown = { viewModel.setManualLockdown(true) },
                                onToggleVpnRequest = toggleVpn
                            )
                            1 -> ProtectionScreen(
                                isBn = isBn,
                                protectionLevel = profile?.protectionLevel ?: "MODERATE",
                                localPrefs = localPrefs,
                                permissions = livePerms,
                                blockedWebsites = blockedWebsites,
                                blockedApps = blockedApps,
                                installedApps = installedApps,
                                protectionLogs = protectionLogs,
                                onSetLevel = viewModel::setProtectionLevel,
                                onToggleSafeFlag = viewModel::toggleSafeFlag,
                                onSetDnsPreset = viewModel::setDnsPreset,
                                onToggleVpnRequest = toggleVpn,
                                onAddWebsite = viewModel::addWebsite,
                                onToggleWebsite = viewModel::toggleWebsite,
                                onRemoveWebsite = viewModel::removeWebsite,
                                onUpsertApp = viewModel::upsertBlockedApp,
                                onRemoveApp = viewModel::removeBlockedApp,
                                onToggleReelsFlag = viewModel::toggleReelsFlag,
                                onToggleTamperLock = viewModel::setTamperLock
                            )
                            2 -> FocusAndLockdownScreen(
                                isBn = isBn,
                                profile = profile,
                                localPrefs = localPrefs,
                                permissions = livePerms,
                                focusTimer = focusTimer,
                                focusSessions = focusSessions,
                                screenTimeMinutes = screenTime,
                                appUsageList = appUsage,
                                lockdownSchedules = lockdownSchedules,
                                onSelectFocusMode = viewModel::selectFocusMode,
                                onToggleFocusTimer = { viewModel.toggleFocusTimer(context) },
                                onResetFocusTimer = viewModel::resetFocusTimer,
                                onToggleAlertThreshold = viewModel::toggleAlertThreshold,
                                onUpdateGoals = viewModel::updateGoals,
                                onAddLockdownSchedule = viewModel::addLockdownSchedule,
                                onToggleLockdownSchedule = viewModel::toggleLockdownSchedule,
                                onDeleteLockdownSchedule = viewModel::deleteLockdownSchedule,
                                onTriggerManualLockdown = { viewModel.setManualLockdown(true) }
                            )
                            3 -> IslamicScreen(
                                isBn = isBn,
                                hadiths = hadiths,
                                favorites = favoriteHadiths,
                                prayerSchedule = prayerSchedule,
                                localPrefs = localPrefs,
                                permissions = livePerms,
                                habits = habits,
                                todayKey = viewModel.todayKey(),
                                onToggleFavorite = viewModel::toggleFavoriteHadith,
                                onSetPrayerPrefs = viewModel::setPrayerPreferences,
                                onSetAutoSilent = viewModel::setAutoSilentPrayer,
                                onAddHabit = viewModel::addHabit,
                                onToggleHabitToday = viewModel::toggleHabitToday,
                                onDeleteHabit = viewModel::deleteHabit
                            )
                            else -> MoreScreen(
                                isBn = isBn,
                                isSuperAdmin = viewModel.isSuperAdmin,
                                profile = profile,
                                localPrefs = localPrefs,
                                familyLinks = familyLinks,
                                partnerLinks = partnerLinks,
                                announcements = announcements,
                                appConfig = appConfig,
                                adminUsers = adminUsers,
                                onThemeChange = viewModel::setThemeMode,
                                onLanguageChange = viewModel::setLanguage,
                                onUpdateDisplayName = viewModel::updateDisplayName,
                                onToggleNotificationFlag = viewModel::toggleNotificationFlag,
                                onCreateFamilyLink = viewModel::createFamilyLink,
                                onDeleteFamilyLink = viewModel::deleteFamilyLink,
                                onCreatePartnerLink = viewModel::createPartnerLink,
                                onUpdatePartnerSharing = viewModel::updatePartnerSharing,
                                onDeletePartnerLink = viewModel::deletePartnerLink,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onExportJson = viewModel::buildExportJson,
                                onSignOut = { performSignOut(CredentialManager.create(context), scope) },
                                onDeleteAccount = {
                                    viewModel.deleteProfile {
                                        performSignOut(CredentialManager.create(context), scope)
                                    }
                                },
                                onAdminLoadUsers = viewModel::adminLoadUsers,
                                onAdminToggleSuspend = viewModel::adminToggleSuspend,
                                onAdminPublishHadith = viewModel::adminPublishHadith,
                                onAdminPublishAnnouncement = viewModel::adminPublishAnnouncement,
                                onAdminUpdateDeveloper = viewModel::adminUpdateDeveloperProfile
                            )
                        }
                    }
                }
            }
        }
    }
}
