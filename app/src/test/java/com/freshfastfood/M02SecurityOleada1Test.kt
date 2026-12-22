package com.freshfastfood

import com.freshfastfood.core.network.ApiBackendMode
import com.freshfastfood.core.network.ApiEnvironment
import com.freshfastfood.core.network.AuthSessionCoordinator
import com.freshfastfood.core.network.CheckoutIdempotencyStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Deterministic JVM security tests for M02 Oleada 1 (zero external network, zero 6284 calls).
 */
class M02SecurityOleada1Test {

    @Before
    fun setUp() {
        ApiEnvironment.resetLockForTest()
        AuthSessionCoordinator.resetOnNewSession()
        AuthSessionCoordinator.onSessionExpired = null
        CheckoutIdempotencyStore.clear()
    }

    @After
    fun tearDown() {
        ApiEnvironment.resetLockForTest()
        AuthSessionCoordinator.resetOnNewSession()
        AuthSessionCoordinator.onSessionExpired = null
        CheckoutIdempotencyStore.clear()
    }

    @Test
    fun apiEnvironment_separatesMockIntegratedAndProductionWithoutPhpFallback() {
        assertEquals(ApiEnvironment.MOCK_LAB, ApiEnvironment.resolve("http://127.0.0.1:18080/", isDebug = true))
        assertEquals(ApiBackendMode.LEGACY_PHP, ApiEnvironment.backendMode("http://127.0.0.1:18080/", isDebug = true))
        assertFalse(ApiEnvironment.usesNestJs("http://127.0.0.1:18080/", isDebug = true))

        assertEquals(ApiEnvironment.INTEGRATED_LAB, ApiEnvironment.resolve("http://127.0.0.1:6284/", isDebug = true))
        assertEquals(ApiBackendMode.NESTJS_V1, ApiEnvironment.backendMode("http://127.0.0.1:6284/", isDebug = true))
        assertTrue(ApiEnvironment.usesNestJs("http://127.0.0.1:6284/", isDebug = true))

        // SEC-12: release HTTPS must resolve PRODUCTION and keep NESTJS_V1 (never fall back to PHP)
        assertEquals(ApiEnvironment.PRODUCTION, ApiEnvironment.resolve("https://api.example.invalid/", isDebug = false))
        assertEquals(ApiBackendMode.NESTJS_V1, ApiEnvironment.backendMode("https://api.example.invalid/", isDebug = false))
        assertTrue(ApiEnvironment.usesNestJs("https://api.example.invalid/", isDebug = false))

        // Distinct session namespaces per environment
        val nsMock = ApiEnvironment.sessionNamespace("http://127.0.0.1:18080/", isDebug = true)
        val nsInt = ApiEnvironment.sessionNamespace("http://127.0.0.1:6284/", isDebug = true)
        val nsProd = ApiEnvironment.sessionNamespace("https://api.example.invalid/", isDebug = false)
        assertNotEquals(nsMock, nsInt)
        assertNotEquals(nsInt, nsProd)
    }

    @Test
    fun apiEnvironment_rejectsInvalidConfigsAndMidSessionSwitching() {
        val invalid = listOf(
            "" to true,
            "ftp://127.0.0.1:18080/" to true,
            "http://127.0.0.1:9999/" to true,
            "http://127.0.0.1:6284/" to false,
            "http://api.example.invalid/" to false
        )
        for ((url, debug) in invalid) {
            try {
                ApiEnvironment.resolve(url, debug)
                fail("Expected exception for url=$url isDebug=$debug")
            } catch (_: RuntimeException) {
                // expected fail-closed
            }
        }

        // Debug targeting production host must fail assertLabSafe
        try {
            ApiEnvironment.assertLabSafe("https://api.example.invalid/", isDebug = true)
            fail("Expected assertLabSafe to reject production host in debug")
        } catch (_: IllegalStateException) {
            // expected
        }

        // Process lock blocks mid-session environment change
        ApiEnvironment.lockForProcess("http://127.0.0.1:18080/", isDebug = true)
        try {
            ApiEnvironment.lockForProcess("http://127.0.0.1:6284/", isDebug = true)
            fail("Expected mid-session environment switch to be blocked")
        } catch (_: IllegalStateException) {
            // expected
        }
    }

    @Test
    fun authSessionCoordinator_handlesConcurrent401SingleFlightAndIgnores403Or500() {
        val triggerCount = AtomicInteger(0)
        AuthSessionCoordinator.onSessionExpired = { triggerCount.incrementAndGet() }

        // 403 Forbidden, 500 Server Error, and auth routes must NOT clear session
        assertFalse(AuthSessionCoordinator.handleHttpStatus(403, hasAuthHeader = true, isAuthEndpoint = false))
        assertFalse(AuthSessionCoordinator.handleHttpStatus(500, hasAuthHeader = true, isAuthEndpoint = false))
        assertFalse(AuthSessionCoordinator.handleHttpStatus(401, hasAuthHeader = true, isAuthEndpoint = true))
        assertFalse(AuthSessionCoordinator.handleHttpStatus(401, hasAuthHeader = false, isAuthEndpoint = false))
        assertEquals(0, triggerCount.get())

        // 8 concurrent 401s must trigger session expiration exactly ONCE
        val threads = 8
        val latch = CountDownLatch(1)
        val done = CountDownLatch(threads)
        val pool = Executors.newFixedThreadPool(threads)
        repeat(threads) {
            pool.submit {
                latch.await()
                AuthSessionCoordinator.handleHttpStatus(401, hasAuthHeader = true, isAuthEndpoint = false)
                done.countDown()
            }
        }
        latch.countDown()
        done.await()
        pool.shutdownNow()
        assertEquals(1, triggerCount.get())

        // Resetting on new login re-arms the guard
        AuthSessionCoordinator.resetOnNewSession()
        assertTrue(AuthSessionCoordinator.handleHttpStatus(401, hasAuthHeader = true, isAuthEndpoint = false))
        assertEquals(2, triggerCount.get())
    }

    @Test
    fun authSessionCoordinator_logoutReportsLocalVsRemoteRevocationHonestly() {
        var localCleared = false
        val offlineOutcome = AuthSessionCoordinator.executeLogout(
            usesNestJs = true,
            hasToken = true,
            remoteLogoutCall = { throw java.io.IOException("offline") },
            clearLocalSession = { localCleared = true }
        )
        assertTrue(localCleared)
        assertTrue(offlineOutcome.localCleared)
        assertTrue(offlineOutcome.remoteAttempted)
        assertFalse(offlineOutcome.remoteRevoked)

        val onlineOutcome = AuthSessionCoordinator.executeLogout(
            usesNestJs = true,
            hasToken = true,
            remoteLogoutCall = { true },
            clearLocalSession = { }
        )
        assertTrue(onlineOutcome.remoteAttempted)
        assertTrue(onlineOutcome.remoteRevoked)
    }

    @Test
    fun checkoutIdempotencyStore_reusesKeyOnRetryAndRotatesOnNewCartOrCompletion() {
        val fp1 = "addr1|pay1|2026-12-22|12:00|[p1x2]"
        val k1 = CheckoutIdempotencyStore.getOrCreateKey(fp1)
        val k1Retry = CheckoutIdempotencyStore.getOrCreateKey(fp1)
        assertEquals(k1, k1Retry)

        val fp2 = "addr1|pay1|2026-12-22|12:00|[p1x3]"
        val k2 = CheckoutIdempotencyStore.getOrCreateKey(fp2)
        assertNotEquals(k1, k2)

        CheckoutIdempotencyStore.markCompleted(fp2)
        val k3 = CheckoutIdempotencyStore.getOrCreateKey(fp2)
        assertNotEquals(k2, k3)
    }
}
