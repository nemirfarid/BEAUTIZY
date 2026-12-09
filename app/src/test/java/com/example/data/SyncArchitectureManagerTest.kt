package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SyncArchitectureManagerTest {

    @Test
    fun offlineMode_marksOutboxEntriesLocalOnly() {
        assertEquals(SyncRecordStatus.LOCAL_ONLY.code, initialSyncStatus(isRemoteConfigured = false))
    }

    @Test
    fun configuredRemote_marksOutboxEntriesPendingSync() {
        assertEquals(SyncRecordStatus.PENDING_SYNC.code, initialSyncStatus(isRemoteConfigured = true))
    }
}
