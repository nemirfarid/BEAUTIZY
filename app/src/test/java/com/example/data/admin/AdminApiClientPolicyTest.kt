package com.example.data.admin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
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
    fun acceptsHttpsAndExplicitLocalEmulatorHosts() {
        validateAdminApiBaseUrl("https://admin.example.test")
        validateAdminApiBaseUrl("http://localhost:8080")
        validateAdminApiBaseUrl("http://127.0.0.1:8080")
        validateAdminApiBaseUrl("http://10.0.2.2:8080")
    }

    @Test
    fun rejectsCleartextRemoteHostsAndEmbeddedApiPaths() {
        assertThrows(IllegalArgumentException::class.java) {
            validateAdminApiBaseUrl("http://admin.example.test")
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateAdminApiBaseUrl("https://admin.example.test/v1/admin")
        }
    }

    @Test
    fun rejectsCredentialsQueryFragmentsAndMissingHosts() {
        listOf(
            "https://user:password@admin.example.test",
            "https://admin.example.test?token=secret",
            "https://admin.example.test#admin",
            "https:///missing-host"
        ).forEach { candidate ->
            assertThrows(IllegalArgumentException::class.java) {
                validateAdminApiBaseUrl(candidate)
            }
        }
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

    @Test
    fun unknownHttpStatusUsesGenericErrorCode() {
        assertEquals("HTTP_ERROR", adminApiFailureFromResponse(418, "").code)
    }

    @Test
    fun auditFiltersRejectReservedPaginationAndUnknownKeys() {
        assertFalse(hasOnlyAllowedAdminAuditFilters(setOf("limit")))
        assertFalse(hasOnlyAllowedAdminAuditFilters(setOf("cursor")))
        assertFalse(hasOnlyAllowedAdminAuditFilters(setOf("unexpected")))
    }

    @Test
    fun auditFiltersAcceptOnlyDocumentedServerFilters() {
        assertEquals(
            true,
            hasOnlyAllowedAdminAuditFilters(
                setOf("action", "actorUid", "targetType", "targetId", "status", "from", "to")
            )
        )
    }

    private class TestConnection(url: URL) : HttpURLConnection(url) {
        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy(): Boolean = false
    }
}
