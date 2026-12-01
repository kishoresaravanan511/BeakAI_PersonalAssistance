package com.example.taskschedulerapp.data

/**
 * Admin identity and sign-in rules for BeakAI.
 * Regular users must use the @beakai.app domain.
 */
object AdminConfig {
    const val ADMIN_EMAIL = "kishoresaravanan511@gmail.com"
    const val USER_DOMAIN = "@beakai.app"

    fun getAdminPassword(): String {
        return AdminPasswordProvider.ADMIN_PASSWORD
    }

    fun isAdminEmail(email: String): Boolean {
        return email.lowercase().trim() == ADMIN_EMAIL
    }

    fun isAllowedEmail(email: String): Boolean {
        val normalized = email.lowercase().trim()
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(normalized).matches()) return false
        return isAdminEmail(normalized) || normalized.endsWith(USER_DOMAIN)
    }

    fun emailError(email: String): String? {
        val normalized = email.lowercase().trim()
        if (normalized.isBlank()) return "Please enter your email"
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(normalized).matches()) {
            return "Enter a valid email address"
        }
        if (!isAllowedEmail(normalized)) {
            return "Use your @beakai.app email"
        }
        return null
    }

    fun passwordError(password: String): String? {
        if (password.length < 8) return "Password must be at least 8 characters"
        if (!password.any { it.isUpperCase() }) return "Include at least one uppercase letter"
        if (!password.any { it.isLowerCase() }) return "Include at least one lowercase letter"
        if (!password.any { it.isDigit() }) return "Include at least one number"
        if (!password.any { !it.isLetterOrDigit() }) return "Include at least one special character"
        return null
    }

    /** Returns 91XXXXXXXXXX for a valid Indian mobile, otherwise null. */
    fun indianPhoneKey(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        val ten = when {
            digits.length == 10 && digits.first() in '6'..'9' -> digits
            digits.length == 12 && digits.startsWith("91") && digits[2] in '6'..'9' -> digits.substring(2)
            digits.length == 11 && digits.startsWith("0") && digits[1] in '6'..'9' -> digits.substring(1)
            else -> null
        } ?: return null
        return "91$ten"
    }

    fun indianPhoneError(raw: String): String? {
        if (raw.isBlank()) return "Enter an India-registered mobile number"
        if (indianPhoneKey(raw) == null) return "Enter a valid 10-digit Indian mobile number"
        return null
    }

    fun e164FromPhoneKey(phoneKey: String): String {
        return if (phoneKey.startsWith("+")) phoneKey else "+$phoneKey"
    }
}
