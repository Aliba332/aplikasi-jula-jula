package com.julajula.app.data.local

import android.content.Context
import java.util.UUID

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("julajula_session", Context.MODE_PRIVATE)

    var organizerId: String?
        get() = prefs.getString("organizer_id", null)
        set(value) = prefs.edit().putString("organizer_id", value).apply()

    var isOfflineMode: Boolean
        get() = prefs.getBoolean("is_offline_mode", false)
        set(value) = prefs.edit().putBoolean("is_offline_mode", value).apply()

    fun getOrCreateLocalOfflineId(): String {
        val existing = prefs.getString("local_offline_id", null)
        if (existing != null) return existing
        val newId = UUID.randomUUID().toString()
        prefs.edit().putString("local_offline_id", newId).apply()
        return newId
    }

    fun clearSession() {
        val savedOfflineId = prefs.getString("local_offline_id", null)
        prefs.edit().clear().apply()
        if (savedOfflineId != null) {
            prefs.edit().putString("local_offline_id", savedOfflineId).apply()
        }
    }

    companion object {
        fun generateCode(prefix: String): String {
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val randomPart = (1..5).map { chars.random() }.joinToString("")
            return "$prefix-$randomPart"
        }

        fun normalizeWhatsAppToEmail(rawPhone: String): String {
            val digits = rawPhone.filter { it.isDigit() }
            val standardized = when {
                digits.startsWith("0") -> "62" + digits.drop(1)
                digits.startsWith("8") -> "62$digits"
                else -> digits
            }
            return "wa$standardized@julajula.app"
        }

        fun formatWhatsAppNumber(rawPhone: String): String {
            val digits = rawPhone.filter { it.isDigit() }
            return when {
                digits.startsWith("0") -> "62" + digits.drop(1)
                digits.startsWith("8") -> "62$digits"
                else -> digits
            }
        }
    }
}
