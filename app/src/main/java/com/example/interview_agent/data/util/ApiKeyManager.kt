package com.example.interview_agent.data.util

import android.content.Context
import android.content.SharedPreferences

class ApiKeyManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "interview_agent_prefs"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val DEFAULT_API_KEY = ""
    }

    fun getApiKey(): String = prefs.getString(KEY_GEMINI_API_KEY, DEFAULT_API_KEY) ?: DEFAULT_API_KEY

    fun setApiKey(key: String) {
        prefs.edit().putString(KEY_GEMINI_API_KEY, key.trim()).apply()
    }

    fun hasApiKey(): Boolean = getApiKey().isNotBlank()
}
