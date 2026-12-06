package com.example

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

private const val TAG = "AppCheckInitializer"
private const val DEBUG_TOKEN_PREF = "firebase_appcheck_debug_token_pref"
private const val DEBUG_TOKEN_KEY = "debug_token"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val prefs: SharedPreferences = context.getSharedPreferences(DEBUG_TOKEN_PREF, Context.MODE_PRIVATE)
        val passedToken = intent?.getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")
        if (!passedToken.isNullOrBlank()) {
            prefs.edit().putString(DEBUG_TOKEN_KEY, passedToken).apply()
            Log.d(TAG, "Persisted App Check debug token from intent")
        }
        val storedToken = prefs.getString(DEBUG_TOKEN_KEY, null)
        if (!storedToken.isNullOrBlank()) {
            System.setProperty("firebase.appcheck.debug.token", storedToken)
            Log.d(TAG, "Set firebase.appcheck.debug.token property")
        }

        val appReady = FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        if (!appReady) {
            Log.w(TAG, "FirebaseApp unavailable at launch; skipping App Check initialization")
            return
        }

        val firebaseAppCheck = Firebase.appCheck
        firebaseAppCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )
        Log.d(TAG, "Installed DebugAppCheckProviderFactory for Firebase App Check")
    } catch (t: Throwable) {
        Log.e(TAG, "Failed to initialize Firebase App Check", t)
    }
}
