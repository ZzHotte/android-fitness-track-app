package com.example.gmapdemo.utils

import android.content.Context
import android.content.SharedPreferences

class PrefManager(context: Context) {

    private val PREF_NAME = "user_prefs"
    private val KEY_USER_EMAIL = "user_email"
    private val KEY_USER_NAME = "user_name"

    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    // Save user email
    fun saveUserEmail(email: String) {
        sharedPreferences.edit().putString(KEY_USER_EMAIL, email).apply()
    }

    // Retrieve user email
    fun getUserEmail(): String? {
        return sharedPreferences.getString(KEY_USER_EMAIL, null)
    }

    // Save user name
    fun saveUserName(name: String) {
        sharedPreferences.edit().putString(KEY_USER_NAME, name).apply()
    }

    // Retrieve user name
    fun getUserName(): String? {
        return sharedPreferences.getString(KEY_USER_NAME, null)
    }

    // Clear user email (optional)
    fun clear() {
        sharedPreferences.edit().clear().apply()
    }

    companion object {
        @Volatile
        private var INSTANCE: PrefManager? = null

        fun getInstance(context: Context): PrefManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PrefManager(context).also { INSTANCE = it }
            }
        }
    }
}