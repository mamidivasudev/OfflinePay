package com.offlinepay.app.lock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockManagerTest {

    @Test
    fun `cold start locks when enabled and onboarding done`() {
        assertTrue(
            AppLockManager.shouldLock(
                enabled = true,
                onboardingDone = true,
                unlockedFlag = false,
                lastStopMs = null,
                nowMs = 10_000L
            )
        )
    }

    @Test
    fun `within grace period does not lock`() {
        assertFalse(
            AppLockManager.shouldLock(
                enabled = true,
                onboardingDone = true,
                unlockedFlag = true,
                lastStopMs = 100_000L,
                nowMs = 160_000L,
                graceMs = 60_000L
            )
        )
    }

    @Test
    fun `after grace period locks`() {
        assertTrue(
            AppLockManager.shouldLock(
                enabled = true,
                onboardingDone = true,
                unlockedFlag = true,
                lastStopMs = 100_000L,
                nowMs = 160_001L,
                graceMs = 60_000L
            )
        )
    }

    @Test
    fun `disabled lock never locks`() {
        assertFalse(
            AppLockManager.shouldLock(
                enabled = false,
                onboardingDone = true,
                unlockedFlag = false,
                lastStopMs = 0L,
                nowMs = 500_000L
            )
        )
    }

    @Test
    fun `onboarding not done never locks`() {
        assertFalse(
            AppLockManager.shouldLock(
                enabled = true,
                onboardingDone = false,
                unlockedFlag = false,
                lastStopMs = 0L,
                nowMs = 500_000L
            )
        )
    }
}
