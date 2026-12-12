package com.example.data

import com.example.BuildConfig

/**
 * Demo records ([DÉMO] salons, appointments, orders…) are only for test builds.
 * A published (release) build must never write them, locally or in a user's account.
 */
object DemoDataPolicy {
    /** True only in debug builds that were not built with -Pbeautizy.demoData=false. */
    val seedingAllowed: Boolean
        get() = isSeedingAllowed(BuildConfig.DEBUG, BuildConfig.DEMO_DATA_ENABLED)

    fun isSeedingAllowed(isDebugBuild: Boolean, demoDataEnabled: Boolean = true): Boolean =
        isDebugBuild && demoDataEnabled
}
