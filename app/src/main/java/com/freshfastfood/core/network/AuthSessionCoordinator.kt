package com.freshfastfood.core.network

import java.util.concurrent.atomic.AtomicBoolean

data class LogoutOutcome(
    val localCleared: Boolean,
    val remoteAttempted: Boolean,
    val remoteRevoked: Boolean
)

/**
 * Thread-safe, single-flight HTTP 401 session guard (M02-A02 / SEC-01, SEC-02).
 * - Deduplicates concurrent 401 responses to prevent redirect loops.
 * - Never invalidates session on 403 Forbidden, 5xx, or network errors.
 */
object AuthSessionCoordinator {
    private val handlingUnauthorized = AtomicBoolean(false)

    @Volatile
    var onSessionExpired: (() -> Unit)? = null

    fun handleHttpStatus(httpCode: Int, hasAuthHeader: Boolean, isAuthEndpoint: Boolean): Boolean {
        if (httpCode != 401 || !hasAuthHeader || isAuthEndpoint) {
            return false
        }
        if (handlingUnauthorized.compareAndSet(false, true)) {
            onSessionExpired?.invoke()
            return true
        }
        return false
    }

    fun resetOnNewSession() {
        handlingUnauthorized.set(false)
    }

    fun executeLogout(
        usesNestJs: Boolean,
        hasToken: Boolean,
        remoteLogoutCall: () -> Boolean,
        clearLocalSession: () -> Unit
    ): LogoutOutcome {
        var remoteAttempted = false
        var remoteRevoked = false
        if (usesNestJs && hasToken) {
            remoteAttempted = true
            remoteRevoked = runCatching { remoteLogoutCall() }.getOrDefault(false)
        }
        clearLocalSession()
        handlingUnauthorized.set(false)
        return LogoutOutcome(
            localCleared = true,
            remoteAttempted = remoteAttempted,
            remoteRevoked = remoteRevoked
        )
    }
}
