package com.remnantbox.backend.auth

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

object AuthRateLimiter {

    private data class AttemptWindow(
        val count: Int,
        val windowStartMs: Long,
        val windowMs: Long
    )

    private val buckets = ConcurrentHashMap<String, AttemptWindow>()

    // Run automatic cleanup every 5 minutes.
    private val cleanupExecutor = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "auth-rate-limiter-cleanup").apply {
            isDaemon = true
        }
    }

    init {
        cleanupExecutor.scheduleAtFixedRate(
            { cleanupExpiredEntries() },
            5,
            5,
            TimeUnit.MINUTES
        )
    }

    fun isBlocked(key: String, maxAttempts: Int, windowMs: Long): Boolean {
        val now = System.currentTimeMillis()
        val entry = buckets[key] ?: return false

        if (now - entry.windowStartMs >= windowMs) {
            buckets.remove(key, entry)
            return false
        }

        return entry.count >= maxAttempts
    }

    fun recordAttempt(key: String, windowMs: Long) {
        val now = System.currentTimeMillis()

        buckets.compute(key) { _, existing ->
            if (existing == null || now - existing.windowStartMs >= windowMs) {
                AttemptWindow(
                    count = 1,
                    windowStartMs = now,
                    windowMs = windowMs
                )
            } else {
                existing.copy(count = existing.count + 1)
            }
        }
    }

    fun reset(key: String) {
        buckets.remove(key)
    }

    private fun cleanupExpiredEntries() {
        val now = System.currentTimeMillis()

        buckets.entries.removeIf { entry ->
            now - entry.value.windowStartMs >= entry.value.windowMs
        }
    }
}
