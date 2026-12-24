/*
 * Mirrly TG Proxy - Native MTProto & Cloudflare WebSocket Proxy for Android
 * Copyright (C) 2026 R1Xern (Mirrly Dev)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.mirrly.tgproxy.service

import org.junit.Assert.assertEquals
import org.junit.Test

class WakeLockTransitionPolicyTest {

    @Test
    fun upgradesHeldTransitionalWakeLockToIndefinite() {
        val action = WakeLockTransitionPolicy.resolveAction(
            isHeld = true,
            isCurrentlyIndefinite = false,
            requestedTimeoutMs = -1L
        )
        assertEquals(WakeLockAction.ACQUIRE_INDEFINITE, action)
    }

    @Test
    fun acquiresTimedWhenNotHeld() {
        val action = WakeLockTransitionPolicy.resolveAction(
            isHeld = false,
            isCurrentlyIndefinite = false,
            requestedTimeoutMs = 10_000L
        )
        assertEquals(WakeLockAction.ACQUIRE_TIMED, action)
    }

    @Test
    fun refreshesTimedWhenHeldAsTimed() {
        val action = WakeLockTransitionPolicy.resolveAction(
            isHeld = true,
            isCurrentlyIndefinite = false,
            requestedTimeoutMs = 10_000L
        )
        assertEquals(WakeLockAction.ACQUIRE_TIMED, action)
    }

    @Test
    fun skipsReacquireWhenAlreadyHeldIndefinitely() {
        val action = WakeLockTransitionPolicy.resolveAction(
            isHeld = true,
            isCurrentlyIndefinite = true,
            requestedTimeoutMs = -1L
        )
        assertEquals(WakeLockAction.NOOP, action)
    }

    @Test
    fun doesNotDowngradeHeldIndefiniteWakeLockToTimed() {
        val action = WakeLockTransitionPolicy.resolveAction(
            isHeld = true,
            isCurrentlyIndefinite = true,
            requestedTimeoutMs = 10_000L
        )
        assertEquals(WakeLockAction.NOOP, action)
    }

    @Test
    fun acquiresIndefiniteWhenNotHeld() {
        val action = WakeLockTransitionPolicy.resolveAction(
            isHeld = false,
            isCurrentlyIndefinite = false,
            requestedTimeoutMs = -1L
        )
        assertEquals(WakeLockAction.ACQUIRE_INDEFINITE, action)
    }
}
