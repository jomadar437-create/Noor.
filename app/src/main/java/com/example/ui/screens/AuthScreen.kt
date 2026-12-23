package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.ui.components.DeveloperCreditRow
import com.example.ui.components.GlossyCard
import com.example.ui.components.GlossyFeatureIcon
import com.example.ui.components.NoorAmbientBackground
import com.example.ui.components.NoorLogoImage
import com.example.ui.theme.NoorArabicFont
import com.example.ui.theme.NoorDeepPurple
import com.example.ui.theme.NoorLavender
import com.example.viewmodel.attemptAutoSignIn
import com.example.viewmodel.onGoogleSignInClicked

@Composable
fun AuthScreen(
    language: String,
    themeMode: String,
    onLanguageChange: (String) -> Unit,
    onThemeChange: (String) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val isBn = language == "bn"
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(450L)
        attemptAutoSignIn(
            context = context,
            credentialManager = CredentialManager.create(context),
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    NoorAmbientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .align(Alignment.Center)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                // Top quick switchers: Language & Theme
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isBn,
                            onClick = { onLanguageChange("bn") },
                            label = { Text("বাংলা") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("auth_lang_bn")
                        )
                        FilterChip(
                            selected = !isBn,
                            onClick = { onLanguageChange("en") },
                            label = { Text("EN") },
                            modifier = Modifier.testTag("auth_lang_en")
                        )
                    }
                    IconButton(
                        onClick = {
                            onThemeChange(if (themeMode == "dark") "light" else "dark")
                        },
                        modifier = Modifier.testTag("auth_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (themeMode == "dark") Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle theme",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Official NOOR Logo
                NoorLogoImage(size = 112.dp)

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "NOOR",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = 3.sp
                )
                Text(
                    text = "نور",
                    fontFamily = NoorArabicFont,
                    fontSize = 30.sp,
                    color = NoorLavender,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "YOUR DIGITAL LIFE, PROTECTED.",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.4.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (isBn)
                        "ক্ষতিকর কন্টেন্ট থেকে সুরক্ষা, ফোকাস নিয়ন্ত্রণ, ডিভাইস লকডাউন এবং সহীহ হাদিস ও নামাজের সময়—সম্পূর্ণ ফ্রি, কোনো সাবস্ক্রিপশন নেই।"
                    else
                        "Safe browsing protection, focus control, device lockdown, verified Hadith, and prayer times — 100% free with zero subscriptions.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                GlossyCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        FeatureHighlightRow(
                            icon = Icons.Rounded.Shield,
                            title = if (isBn) "নিরাপদ ইন্টারনেট ও অ্যাপ ব্লকার" else "Safe Internet & App Blocker",
                            subtitle = if (isBn) "DNS সুরক্ষা, ওয়েবসাইট ও রিলস/শর্টস নিয়ন্ত্রণ" else "DNS filter, website & Reels/Shorts control"
                        )
                        FeatureHighlightRow(
                            icon = Icons.Rounded.Lock,
                            title = if (isBn) "ডিভাইস লকডাউন ও ফোকাস" else "Device Lockdown & Focus",
                            subtitle = if (isBn) "কাস্টম সময়সূচি ও জরুরি কল ডায়ালারসহ" else "Custom schedules with full phone dialer"
                        )
                        FeatureHighlightRow(
                            icon = Icons.Rounded.MenuBook,
                            title = if (isBn) "সহীহ হাদিস ও নামাজের সময়" else "Verified Hadith & Prayer Times",
                            subtitle = if (isBn) "আরবি, বাংলা উচ্চারণ ও সহজ অর্থসহ" else "Arabic RTL, Bengali pronunciation & meaning"
                        )
                        FeatureHighlightRow(
                            icon = Icons.Rounded.VerifiedUser,
                            title = if (isBn) "১০০% ফ্রি ও নিরাপদ সিঙ্ক" else "100% Free & Secure Cloud Sync",
                            subtitle = if (isBn) "বিজ্ঞাপনমুক্ত এবং পরিবারবান্ধব সুরক্ষা" else "Ad-free with parental & partner sync"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                Button(
                    onClick = {
                        isLoading = true
                        errorMessage = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = CredentialManager.create(context),
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NoorLavender,
                        contentColor = NoorDeepPurple
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = NoorDeepPurple,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isBn) "Google দিয়ে নিরাপদে প্রবেশ করুন" else "Sign in with Google",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (isBn)
                        "কোনো পাসওয়ার্ড সংরক্ষণ করা হয় না। আপনার ডেটা সুরক্ষিতভাবে সিঙ্ক হয়।"
                    else
                        "Secured with Google Sign-In. No passwords collected or stored.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))
                DeveloperCreditRow()
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlossyFeatureIcon(icon = icon, contentDescription = title, size = 40.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}
