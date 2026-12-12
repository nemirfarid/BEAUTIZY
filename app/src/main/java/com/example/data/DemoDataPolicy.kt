package com.example.data

import com.example.BuildConfig

/**
 * Demo records ([DÉMO] salons, appointments, orders…) are only for test builds.
 * A published (release) build must never write them, locally or in a user's account.
 */
object DemoDataPolicy {
    /** True only in debug builds. */
    val seedingAllowed: Boolean
        get() = isSeedingAllowed(BuildConfig.DEBUG)

    fun isSeedingAllowed(isDebugBuild: Boolean): Boolean = isDebugBuild
}
