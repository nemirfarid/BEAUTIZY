package com.example

import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Runs only with testReleaseUnitTest: the release build must never use the App Check debug provider. */
class AppCheckReleaseProviderTest {

    @Test
    fun releaseSelectorIsNotTheDebugProvider() {
        assertFalse(AppCheckProviderSelector.IS_DEBUG_PROVIDER)
    }

    @Test
    fun releaseSelectorReturnsPlayIntegrity() {
        assertTrue(AppCheckProviderSelector.factory() is PlayIntegrityAppCheckProviderFactory)
    }

    @Test
    fun debugProviderLibraryIsAbsentFromReleaseClasspath() {
        try {
            Class.forName("com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory")
            fail("firebase-appcheck-debug must not be on the release classpath")
        } catch (expected: ClassNotFoundException) {
            // expected
        }
    }
}
