package com.beakai.app

import android.app.Application
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import com.beakai.app.receiver.AlarmReceiver
import com.beakai.app.receiver.DailyQuestionReceiver
import com.google.firebase.FirebaseApp

class BeakAIApp : Application() {
    override fun onCreate() {
        super.onCreate()

        // Pre-create all notification channels at app start so they exist
        // before any alarm or broadcast receiver fires.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            AlarmReceiver.ensureChannels(manager)
            DailyQuestionReceiver.ensureChannel(manager)
        }

        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        } catch (e: Exception) {
            Log.e("BeakAIApp", "Firebase init skipped: ${e.message}")
        }
    }
}
