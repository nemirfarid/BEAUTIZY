package com.example.data.admin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.net.HttpURLConnection
import java.net.URL

@RunWith(RobolectricTestRunner::class)
class AdminApiClientPolicyTest {

    @Test
    fun redirectFollowingIsDisabledForCredentialBearingRequests() {
        val connection = TestConnection(URL("http://localhost/redirect"))

        preventCredentialRedirects(connection)

        assertFalse(connection.instanceFollowRedirects)
    }

    @Test
    fun mapsAuthenticationAndAuthorizationErrors() {
        assertEquals("UNAUTHENTICATED", adminApiFailureFromResponse(401, "").code)
        assertEquals("PERMISSION_DENIED", adminApiFailureFromResponse(403, "").code)
    }

    @Test
    fun mapsConflictAndRateLimitErrors() {
        assertEquals("CONFLICT", adminApiFailureFromResponse(409, "").code)
        val rateLimited = adminApiFailureFromResponse(429, """{"message":"Slow down"}""", 30)

        assertEquals("RATE_LIMITED", rateLimited.code)
        assertEquals(30L, rateLimited.retryAfterSeconds)
        assertEquals("Slow down", rateLimited.message)
    }

    @Test
    fun preservesServerErrorCodeAndMessageWhenProvided() {
        val error = adminApiFailureFromResponse(
            409,
            """{"error":"CATEGORY_VERSION_CONFLICT","message":"Reload the catalogue"}"""
        )

        assertEquals(409, error.httpStatus)
        assertEquals("CATEGORY_VERSION_CONFLICT", error.code)
        assertEquals("Reload the catalogue", error.message)
    }

    @Test
    fun malformedErrorBodyUsesSafeFallback() {
        val error = adminApiFailureFromResponse(503, "not-json")

        assertEquals(503, error.httpStatus)
        assertEquals("SERVER_ERROR", error.code)
        assertEquals("Admin API request failed", error.message)
    }

    private class TestConnection(url: URL) : HttpURLConnection(url) {
        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy(): Boolean = false
    }
}
