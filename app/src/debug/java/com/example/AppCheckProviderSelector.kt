package com.example

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * DEBUG builds only: Firebase App Check debug provider.
 * The debug token may be injected through the FIREBASE_APPCHECK_DEBUG_TOKEN Intent extra
 * (AI Studio / local testing). This source set is never packaged in release builds.
 */
internal object AppCheckProviderSelector {
    private const val TAG = "AppCheckProvider"
    private const val DEBUG_TOKEN_PREF = "firebase_appcheck_debug_token_pref"
    private const val DEBUG_TOKEN_KEY = "debug_token"

    const val IS_DEBUG_PROVIDER = true

    fun prepare(context: Context, intent: Intent?) {
        val prefs = context.getSharedPreferences(DEBUG_TOKEN_PREF, Context.MODE_PRIVATE)
        val passedToken = intent?.getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")
        if (!passedToken.isNullOrBlank()) {
            prefs.edit().putString(DEBUG_TOKEN_KEY, passedToken).apply()
            Log.d(TAG, "Persisted App Check debug token from intent")
        }
        val storedToken = prefs.getString(DEBUG_TOKEN_KEY, null)
        if (!storedToken.isNullOrBlank()) {
            System.setProperty("firebase.appcheck.debug.token", storedToken)
        }
    }

    fun factory(): AppCheckProviderFactory = DebugAppCheckProviderFactory.getInstance()
}
