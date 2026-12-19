package com.example.bangkit

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AlarmService : Service() {

    companion object {
        const val AKSI_START = "com.example.bangkit.START_ALARM"
        const val AKSI_STOP = "com.example.bangkit.STOP_ALARM"
        const val CHANNEL_ID = "bangkit_alarm_channel"
        const val NOTIF_ID = 1
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        buatNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            AKSI_STOP -> {
                hentikanAlarm()
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                mulaiAlarm()
            }
        }
        return START_STICKY
    }

    private fun mulaiAlarm() {
        AlarmState.aktif = true
        AlarmState.progres = 0

        startForeground(NOTIF_ID, buatNotifikasi())
        AlarmPlayer.mulai(this)
        bukaLayarAlarm()

        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            val prefs = getSharedPreferences("bangkit_prefs", Context.MODE_PRIVATE)
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)

            while (isActive && AlarmState.aktif) {
                val persenVolume = prefs.getInt("volume_alarm_persen", 30)
                val targetVol = (maxVol * (persenVolume / 100f)).toInt().coerceIn(1, maxVol)

                val sekarang = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
                if (sekarang != targetVol) {
                    audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetVol, 0)
                }

                if (!AlarmState.layarTampil) {
                    bukaLayarAlarm()
                }

                delay(200L)
            }
        }
    }

    private fun bukaLayarAlarm() {
        val alarmIntent = Intent(this, AlarmActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
        }
        startActivity(alarmIntent)
    }

    private fun hentikanAlarm() {
        AlarmState.aktif = false
        monitorJob?.cancel()
        AlarmPlayer.berhenti()
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun buatNotifikasi(): Notification {
        val fullScreenIntent = Intent(this, AlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            0,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bangkit_logo)
            .setContentTitle("Bangkit — Waktunya Bangun!")
            .setContentText("Selesaikan misi untuk mematikan alarm.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .build()
    }

    private fun buatNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Alarm Bangkit",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi prioritas tinggi untuk membunyikan alarm Bangkit"
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        AlarmPlayer.berhenti()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}