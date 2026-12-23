package com.muslimtimekeeper.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val act = intent?.action ?: return
        val prayerName = intent.getStringExtra("PRAYER_NAME") ?: ""
        val svcIntent = Intent(context, GuardianService::class.java).apply {
            action = act
            putExtra("PRAYER_NAME", prayerName)
        }
        try {
            ContextCompat.startForegroundService(context, svcIntent)
        } catch (_: Exception) { }
    }
}
