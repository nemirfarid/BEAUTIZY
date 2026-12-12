package com.example

import org.junit.Assert.assertTrue
import org.junit.Test

/** Runs only with testDebugUnitTest: debug builds keep the App Check debug provider. */
class AppCheckDebugProviderTest {

    @Test
    fun debugSelectorUsesTheDebugProvider() {
        assertTrue(AppCheckProviderSelector.IS_DEBUG_PROVIDER)
    }
}
