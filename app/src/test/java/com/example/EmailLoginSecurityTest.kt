package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.BeautizyPreferencesRepository
import com.example.data.UserPreferencesState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Typing an e-mail must not sign anyone in: only a session on the BEAUTIZY server does. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EmailLoginSecurityTest {

    @Test
    fun defaultStateIsSignedOut() {
        assertFalse(UserPreferencesState().isLoggedIn)
    }

    @Test
    fun savingProfileDetailsDoesNotSignIn() = runBlocking {
        val repo = BeautizyPreferencesRepository(ApplicationProvider.getApplicationContext<Context>())
        repo.setLoggedIn(false)
        repo.updateProfile(fullName = "Test User", phone = "+213 551 00 22 33", email = "test@example.com")
        val prefs = repo.preferencesFlow.first()
        assertFalse(prefs.isLoggedIn)
        assertEquals("test@example.com", prefs.userEmail)

        repo.setLoggedIn(true)
        assertTrue(repo.preferencesFlow.first().isLoggedIn)
        repo.setLoggedIn(false)
        assertFalse(repo.preferencesFlow.first().isLoggedIn)
    }
}
