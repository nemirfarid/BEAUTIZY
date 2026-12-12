package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** App data must not be copied to Google cloud backup (data stays in Algeria). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupPolicySecurityTest {

    @Test
    fun cloudBackupIsDisabled() {
        val info = ApplicationProvider.getApplicationContext<Context>().applicationInfo
        assertEquals(0, info.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }
}
