package com.example.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NoorProtectionRuntime {
    private val _vpnActive = MutableStateFlow(false)
    val vpnActive: StateFlow<Boolean> = _vpnActive.asStateFlow()

    private val _accessibilityConnected = MutableStateFlow(false)
    val accessibilityConnected: StateFlow<Boolean> = _accessibilityConnected.asStateFlow()

    @Volatile
    var blockedPackages: Set<String> = emptySet()

    @Volatile
    var reelsFlags: Map<String, Boolean> = emptyMap()

    @Volatile
    var lockdownActive: Boolean = false

    fun setVpnActive(active: Boolean) { _vpnActive.value = active }
    fun setAccessibilityConnected(connected: Boolean) { _accessibilityConnected.value = connected }
}

class NoorVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopVpn()
            return START_NOT_STICKY
        }
        val dnsIp = intent?.getStringExtra(EXTRA_DNS_IP)?.takeIf { isValidIpv4(it) } ?: "185.228.168.168"
        startVpn(dnsIp)
        return START_STICKY
    }

    private fun startVpn(dnsIp: String) {
        try {
            ensureChannel()
            val pending = PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )
            val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("NOOR Safe Internet")
                .setContentText("DNS filtering active ($dnsIp)")
                .setContentIntent(pending)
                .setOngoing(true)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }

            vpnInterface?.close()
            vpnInterface = Builder()
                .setSession("NOOR Safe DNS")
                .setMtu(1500)
                .addAddress("10.8.0.2", 32)
                .addDnsServer(dnsIp)
                .addRoute(dnsIp, 32)
                .establish()

            NoorProtectionRuntime.setVpnActive(vpnInterface != null)
        } catch (_: Exception) {
            NoorProtectionRuntime.setVpnActive(false)
            stopSelf()
        }
    }

    private fun stopVpn() {
        try {
            vpnInterface?.close()
        } catch (_: Exception) {
        } finally {
            vpnInterface = null
            NoorProtectionRuntime.setVpnActive(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        try { vpnInterface?.close() } catch (_: Exception) {}
        vpnInterface = null
        NoorProtectionRuntime.setVpnActive(false)
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            mgr?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.vpn_notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
    }

    private fun isValidIpv4(ip: String): Boolean {
        val parts = ip.trim().split(".")
        if (parts.size != 4) return false
        return parts.all { p -> p.toIntOrNull()?.let { it in 0..255 } == true }
    }

    companion object {
        const val ACTION_START = "com.example.noor.VPN_START"
        const val ACTION_STOP = "com.example.noor.VPN_STOP"
        const val EXTRA_DNS_IP = "extra_dns_ip"
        private const val CHANNEL_ID = "noor_vpn_channel"
        private const val NOTIFICATION_ID = 4101
    }
}
