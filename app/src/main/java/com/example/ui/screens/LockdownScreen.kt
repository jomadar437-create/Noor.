package com.example.ui.screens

import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.services.SystemPermissionHelper
import com.example.ui.components.GlossyCard
import com.example.ui.components.NoorLogoImage
import com.example.ui.theme.NoorDanger
import com.example.ui.theme.NoorDeepPurple
import com.example.ui.theme.NoorLavender
import com.example.ui.theme.NoorPrimaryPurple
import com.example.ui.theme.NoorSuccess
import com.example.ui.theme.NoorVoidPurple
import com.example.ui.theme.NoorWhite

/**
 * Dedicated Device Lockdown Screen (Part 11.2 & 11.3):
 * Keeps the device powered ON while restricting distracting apps and exposing a
 * complete phone call interface: Dial Pad, Any-Number Calling, Contact Selection
 * (via zero-permission PickContact), and Emergency Calling.
 */
@Composable
fun LockdownScreen(
    isBn: Boolean,
    onUnlock: () -> Unit
) {
    BackHandler { /* Stay locked until explicit unlock button pressed */ }
    val context = LocalContext.current
    var dialNumber by remember { mutableStateOf("") }

    // Zero-permission Android Contact Picker (no READ_CONTACTS permission required)
    val contactPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { contactUri ->
        if (contactUri != null) {
            try {
                context.contentResolver.query(contactUri, arrayOf(ContactsContract.Contacts._ID), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val id = c.getString(0)
                        context.contentResolver.query(
                            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                            arrayOf(id),
                            null
                        )?.use { pc ->
                            if (pc.moveToFirst()) {
                                dialNumber = pc.getString(0).orEmpty()
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                SystemPermissionHelper.openDialer(context, "")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NoorVoidPurple, NoorDeepPurple, NoorPrimaryPurple)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NoorLogoImage(size = 38.dp)
                Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = NoorLavender, modifier = Modifier.size(22.dp))
                Text(
                    text = if (isBn) "ডিভাইস লকডাউন সক্রিয়" else "DEVICE LOCKDOWN ACTIVE",
                    style = MaterialTheme.typography.titleMedium,
                    color = NoorWhite,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isBn)
                    "ফোন চালু আছে। সাধারণ অ্যাপগুলো সীমিত করা হয়েছে—তবে আপনি যেকোনো নম্বরে কল করতে পারবেন।"
                else
                    "Phone stays ON. Distracting apps are restricted, while calling any number remains available.",
                style = MaterialTheme.typography.bodyMedium,
                color = NoorLavender.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Number Display
            GlossyCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = dialNumber.ifEmpty { if (isBn) "নম্বর লিখুন..." else "Enter any number..." },
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (dialNumber.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f) else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lockdown_dial_display")
                    )
                    if (dialNumber.isNotEmpty()) {
                        IconButton(onClick = { dialNumber = dialNumber.dropLast(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete digit", tint = NoorLavender)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Interactive Dial Pad
            val keypadRows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("*", "0", "#")
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                keypadRows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        row.forEach { digit ->
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(CircleShape)
                                    .clickable { if (dialNumber.length < 20) dialNumber += digit }
                                    .testTag("dial_key_$digit")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = digit,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = NoorWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Call & Contact Picker Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { contactPicker.launch(null) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("lockdown_contacts_button")
                ) {
                    Icon(Icons.Rounded.Contacts, contentDescription = null, tint = NoorLavender)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "কন্টাক্টস" else "Contacts", color = NoorWhite)
                }

                Button(
                    onClick = { SystemPermissionHelper.openDialer(context, dialNumber) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NoorSuccess, contentColor = NoorDeepPurple),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("lockdown_call_button")
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "কল করুন" else "Call", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Emergency Quick Dials
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("999", "112", "911").forEach { emg ->
                    Button(
                        onClick = { SystemPermissionHelper.openDialer(context, emg) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NoorDanger.copy(alpha = 0.22f),
                            contentColor = NoorDanger
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Emergency, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(emg, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            OutlinedButton(
                onClick = onUnlock,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("lockdown_unlock_button")
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = NoorLavender)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isBn) "লকডাউন বন্ধ করুন" else "End Manual Lockdown",
                    color = NoorWhite,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
