package com.example.utils

import android.content.Context
import android.content.SharedPreferences

class UserPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("aal_yasin_user_prefs", Context.MODE_PRIVATE)

    var lastUserId: String?
        get() = prefs.getString("key_last_user_id", null)
        set(value) {
            prefs.edit().putString("key_last_user_id", value).apply()
        }

    var lastUserName: String?
        get() = prefs.getString("key_last_user_name", null)
        set(value) {
            prefs.edit().putString("key_last_user_name", value).apply()
        }

    var hasCompletedInitialLogin: Boolean
        get() = prefs.getBoolean("key_has_completed_login", false)
        set(value) {
            prefs.edit().putBoolean("key_has_completed_login", value).apply()
        }

    var isInitialDataSeeded: Boolean
        get() = prefs.getBoolean("key_is_initial_data_seeded", false)
        set(value) {
            prefs.edit().putBoolean("key_is_initial_data_seeded", value).apply()
        }

    fun clearSession() {
        prefs.edit()
            .remove("key_last_user_id")
            .remove("key_last_user_name")
            .putBoolean("key_has_completed_login", false)
            .apply()
    }
}
