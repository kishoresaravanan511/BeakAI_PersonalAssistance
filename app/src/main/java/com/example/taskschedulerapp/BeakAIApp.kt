package com.example.taskschedulerapp

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp

class BeakAIApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        } catch (e: Exception) {
            Log.e("BeakAIApp", "Firebase init skipped: ${e.message}")
        }
    }
}
