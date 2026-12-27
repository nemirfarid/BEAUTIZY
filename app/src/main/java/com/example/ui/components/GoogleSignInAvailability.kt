package com.example.ui.components

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Whether "Se connecter avec Google" can work in this build. The signed release of 27 Dec 2026
 * is built without Firebase: there, every Google sign-in button and every sentence that sends
 * the customer to Google is hidden, and the BEAUTIZY account is the way in.
 * True by default (previews and tests); MainActivity gives the real value.
 */
val LocalGoogleSignInAvailable = staticCompositionLocalOf { true }
