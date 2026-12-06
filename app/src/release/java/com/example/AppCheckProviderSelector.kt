package com.example

import android.content.Context
import android.content.Intent
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * RELEASE builds: Firebase App Check with Play Integrity (free standard quota).
 * No debug token is ever read from an Intent in release.
 * Requires registering the app's SHA-256 in the Firebase console (see docs/FIREBASE_SETUP.md).
 */
internal object AppCheckProviderSelector {
    const val IS_DEBUG_PROVIDER = false

    @Suppress("UNUSED_PARAMETER")
    fun prepare(context: Context, intent: Intent?) = Unit

    fun factory(): AppCheckProviderFactory = PlayIntegrityAppCheckProviderFactory.getInstance()
}
