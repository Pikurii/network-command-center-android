package com.pikuri.ncc.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pikuri.ncc.MainActivity
import com.pikuri.ncc.R
import com.pikuri.ncc.data.AppSettings
import com.pikuri.ncc.data.NccApiClient
import com.pikuri.ncc.data.SettingsStore
import com.pikuri.ncc.widget.NccWidgetProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class NetworkMonitorWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val store = SettingsStore(applicationContext)
        val settings = store.getSettings()
        if (!settings.isConfigured) return Result.success()

        val api = NccApiClient()
        val prevStatus = store.getLastStatus()
        val prevUnknown = store.getLastUnknownCount()
        val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

        return try {
            val summary = api.fetchSummary(settings)
            val pingStr = summary.pingInternetMs?.let { "${it.toInt()} ms" } ?: "- ms"
            val slaStr = "${summary.sla24hPct}%"
            val dlStr = summary.downloadMbps?.toInt()?.toString() ?: "-"
            val ulStr = summary.uploadMbps?.toInt()?.toString() ?: "-"
            val speedStr = "$dlStr / $ulStr M"

            store.saveMonitorSnapshot(
                status = summary.status,
                unknownCount = summary.devicesUnknown,
                pingText = pingStr,
                slaText = slaStr,
                speedText = speedStr,
                updatedText = timeText,
            )
            NccWidgetProvider.updateAllWidgets(applicationContext)

            if (settings.notifyEnabled && prevStatus != null && prevStatus != summary.status) {
                val isId = settings.lang == "id"
                when {
                    summary.status == "critical" -> sendNotification(
                        id = 1001,
                        title = if (isId) "Jaringan Internet Terputus" else "Network Connection Outage",
                        body = if (isId) {
                            "Koneksi internet terdeteksi putus (RTO) di Network Command Center."
                        } else {
                            "Internet outage detected by Network Command Center."
                        },
                    )
                    summary.status == "warning" && prevStatus == "ok" -> sendNotification(
                        id = 1002,
                        title = if (isId) "Terdeteksi Packet Loss" else "Packet Loss Detected",
                        body = if (isId) {
                            "Packet loss ${summary.packetLossPct?.toInt() ?: 0}% pada koneksi internet."
                        } else {
                            "Internet packet loss at ${summary.packetLossPct?.toInt() ?: 0}%."
                        },
                    )
                    summary.status == "ok" && prevStatus in listOf("critical", "warning", "offline") -> sendNotification(
                        id = 1003,
                        title = if (isId) "Jaringan Kembali Normal" else "Network Recovered",
                        body = if (isId) {
                            "Koneksi stabil kembali (Ping ${summary.pingInternetMs ?: "-"} ms)."
                        } else {
                            "Connection is healthy again (Ping ${summary.pingInternetMs ?: "-"} ms)."
                        },
                    )
                }
            }

            if (settings.notifyEnabled && settings.notifyUnknown && summary.devicesUnknown > prevUnknown) {
                val isId = settings.lang == "id"
                sendNotification(
                    id = 1004,
                    title = if (isId) "Perangkat Asing Terdeteksi" else "Unknown Device Connected",
                    body = if (isId) {
                        "Ada ${summary.devicesUnknown} perangkat asing aktif di jaringan Wi-Fi/LAN."
                    } else {
                        "${summary.devicesUnknown} untrusted device(s) currently active on your network."
                    },
                )
            }

            Result.success()
        } catch (_: Exception) {
            store.saveMonitorSnapshot(
                status = "offline",
                unknownCount = prevUnknown,
                pingText = "OFF",
                slaText = "- %",
                speedText = "- / -",
                updatedText = timeText,
            )
            NccWidgetProvider.updateAllWidgets(applicationContext)
            Result.retry()
        }
    }

    private fun sendNotification(id: Int, title: String, body: String) {
        ensureChannel(applicationContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            applicationContext,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_ncc)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(id, notif)
    }

    companion object {
        private const val WORK_NAME = "ncc_periodic_monitor"
        const val CHANNEL_ID = "ncc_alerts"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Network Alerts",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Outage, recovery, and unknown device alerts from Network Command Center"
                }
                mgr.createNotificationChannel(ch)
            }
        }

        fun schedule(context: Context, settings: AppSettings) {
            val wm = WorkManager.getInstance(context)
            if (!settings.isConfigured || !settings.notifyEnabled) {
                wm.cancelUniqueWork(WORK_NAME)
                return
            }
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<NetworkMonitorWorker>(
                settings.pollMinutes.toLong().coerceAtLeast(15L),
                TimeUnit.MINUTES,
            )
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
        }
    }
}
