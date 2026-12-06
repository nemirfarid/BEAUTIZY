package com.example

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.appCheck

private const val TAG = "AppCheckInitializer"

/**
 * LOT 1 — Installs the App Check provider for the current build type:
 * Debug provider in debug builds (src/debug), Play Integrity in release builds (src/release).
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        AppCheckProviderSelector.prepare(context, intent)

        val appReady = FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        if (!appReady) {
            Log.w(TAG, "FirebaseApp unavailable at launch; skipping App Check initialization")
            return
        }
        Firebase.appCheck.installAppCheckProviderFactory(AppCheckProviderSelector.factory())
        Log.d(TAG, "Installed App Check provider (debug=${AppCheckProviderSelector.IS_DEBUG_PROVIDER})")
    } catch (t: Throwable) {
        Log.e(TAG, "Failed to initialize Firebase App Check", t)
    }
}
