package com.example.taskschedulerapp.data

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.auth.FirebaseAuth

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("beakai_session", Context.MODE_PRIVATE)

    fun saveUserEmail(email: String) {
        val normalized = email.lowercase().trim()
        prefs.edit()
            .putString(KEY_USER_EMAIL, normalized)
            .putBoolean(KEY_LOGGED_IN, true)
            .commit()
    }

    fun getUserEmail(): String? {
        return prefs.getString(KEY_USER_EMAIL, null)
    }

    /**
     * Restores the last signed-in user from local prefs, then Firebase Auth.
     * Explicit logout is remembered so the session is not revived by accident.
     */
    fun restoreSession(): String? {
        val local = prefs.getString(KEY_USER_EMAIL, null)
        if (!local.isNullOrBlank()) {
            prefs.edit().putBoolean(KEY_LOGGED_IN, true).commit()
            return local
        }
        if (prefs.contains(KEY_LOGGED_IN) && !prefs.getBoolean(KEY_LOGGED_IN, false)) {
            return null
        }
        val remote = try {
            FirebaseAuth.getInstance().currentUser?.email
        } catch (_: Exception) {
            null
        }
        if (!remote.isNullOrBlank()) {
            saveUserEmail(remote)
            return remote.lowercase().trim()
        }
        return null
    }

    fun isLoggedIn(): Boolean = restoreSession() != null

    fun logout() {
        prefs.edit()
            .putBoolean(KEY_LOGGED_IN, false)
            .remove(KEY_USER_EMAIL)
            .apply()
    }

    fun saveTheme(isDark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, isDark).apply()
    }

    fun isDarkTheme(): Boolean {
        return prefs.getBoolean(KEY_DARK_THEME, false)
    }

    fun saveGeminiApiKey(apiKey: String) {
        prefs.edit()
            .putString(geminiKey(KEY_GEMINI_API), apiKey.trim())
            .apply()
    }

    fun getGeminiApiKey(): String? {
        val scoped = prefs.getString(geminiKey(KEY_GEMINI_API), null)
        if (!scoped.isNullOrBlank()) return scoped
        return prefs.getString(KEY_GEMINI_API, null)
    }

    fun saveGeminiModelName(modelName: String) {
        prefs.edit()
            .putString(geminiKey(KEY_GEMINI_MODEL), modelName.trim())
            .apply()
    }

    fun getGeminiModelName(): String? {
        val scoped = prefs.getString(geminiKey(KEY_GEMINI_MODEL), null)
        if (!scoped.isNullOrBlank()) return scoped
        return prefs.getString(KEY_GEMINI_MODEL, null)
    }

    fun saveDailyInterview(question: String, answer: String, useCustom: Boolean) {
        prefs.edit()
            .putString(geminiKey(KEY_DAILY_Q), question.trim())
            .putString(geminiKey(KEY_DAILY_A), answer.trim())
            .putBoolean(geminiKey(KEY_DAILY_CUSTOM), useCustom)
            .apply()
    }

    fun getDailyInterviewQuestion(): String = prefs.getString(geminiKey(KEY_DAILY_Q), "").orEmpty()

    fun getDailyInterviewAnswer(): String = prefs.getString(geminiKey(KEY_DAILY_A), "").orEmpty()

    fun useCustomDailyInterview(): Boolean = prefs.getBoolean(geminiKey(KEY_DAILY_CUSTOM), false)

    fun saveTodayInterview(question: String, answer: String) {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        prefs.edit()
            .putString(geminiKey(KEY_TODAY_DATE), today)
            .putString(geminiKey(KEY_TODAY_Q), question.trim())
            .putString(geminiKey(KEY_TODAY_A), answer.trim())
            .apply()
    }

    fun getTodayInterviewIfCurrent(): Pair<String, String>? {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        if (prefs.getString(geminiKey(KEY_TODAY_DATE), "") != today) return null
        val q = prefs.getString(geminiKey(KEY_TODAY_Q), "").orEmpty()
        val a = prefs.getString(geminiKey(KEY_TODAY_A), "").orEmpty()
        if (q.isBlank()) return null
        return q to a
    }

    private fun geminiKey(base: String): String {
        val email = prefs.getString(KEY_USER_EMAIL, null)?.lowercase()?.trim().orEmpty()
        return if (email.isBlank()) base else "${base}_$email"
    }

    companion object {
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_LOGGED_IN = "is_logged_in"
        private const val KEY_DARK_THEME = "is_dark_theme"
        private const val KEY_GEMINI_API = "gemini_api_key"
        private const val KEY_GEMINI_MODEL = "gemini_model_name"
        private const val KEY_DAILY_Q = "daily_interview_q"
        private const val KEY_DAILY_A = "daily_interview_a"
        private const val KEY_DAILY_CUSTOM = "daily_interview_custom"
        private const val KEY_TODAY_DATE = "today_interview_date"
        private const val KEY_TODAY_Q = "today_interview_q"
        private const val KEY_TODAY_A = "today_interview_a"
    }
}
