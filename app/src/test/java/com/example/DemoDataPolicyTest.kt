package com.example

import com.example.data.DemoDataPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Demo records must never be written by a published (release) build. */
class DemoDataPolicyTest {

    @Test
    fun releaseBuildsNeverSeedDemoData() {
        assertFalse(DemoDataPolicy.isSeedingAllowed(isDebugBuild = false))
        assertTrue(DemoDataPolicy.isSeedingAllowed(isDebugBuild = true))
    }

    @Test
    fun policyFollowsThisBuildType() {
        // Run under testReleaseUnitTest in CI: there DEBUG is false, so seeding is off.
        assertEquals(BuildConfig.DEBUG, DemoDataPolicy.seedingAllowed)
    }
}
