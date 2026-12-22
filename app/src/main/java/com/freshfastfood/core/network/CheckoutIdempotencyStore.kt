package com.freshfastfood.core.network

import java.util.UUID

/**
 * Preserves a single idempotency_key across retries of the same logical checkout attempt (M02 / SEC-18).
 * Rotates the key ONLY when the logical order fingerprint changes or after completion.
 */
object CheckoutIdempotencyStore {
    @Volatile
    private var lastFingerprint: String? = null

    @Volatile
    private var currentKey: String? = null

    @Synchronized
    fun getOrCreateKey(fingerprint: String): String {
        val existing = currentKey
        if (existing != null && lastFingerprint == fingerprint) {
            return existing
        }
        val fresh = "ord-${UUID.randomUUID().toString().replace("-", "")}"
        lastFingerprint = fingerprint
        currentKey = fresh
        return fresh
    }

    @Synchronized
    fun markCompleted(fingerprint: String? = null) {
        if (fingerprint == null || fingerprint == lastFingerprint) {
            lastFingerprint = null
            currentKey = null
        }
    }

    @Synchronized
    fun clear() {
        lastFingerprint = null
        currentKey = null
    }
}
