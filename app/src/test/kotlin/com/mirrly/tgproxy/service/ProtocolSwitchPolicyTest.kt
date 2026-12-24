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

import com.mirrly.tgproxy.core.ProxyMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocolSwitchPolicyTest {

    @Test
    fun preservesWasRunningWhenRetargetingDuringActiveSwitchAfterStop() {
        assertTrue(
            ProtocolSwitchPolicy.resolveEffectiveWasRunning(
                serverRunning = false,
                currentlySwitching = true,
                previousWasRunning = true
            )
        )
    }

    @Test
    fun resolvesWasRunningFromServerWhenIdleOrStopped() {
        assertTrue(
            ProtocolSwitchPolicy.resolveEffectiveWasRunning(
                serverRunning = true,
                currentlySwitching = false,
                previousWasRunning = false
            )
        )
        assertFalse(
            ProtocolSwitchPolicy.resolveEffectiveWasRunning(
                serverRunning = false,
                currentlySwitching = false,
                previousWasRunning = true
            )
        )
        assertFalse(
            ProtocolSwitchPolicy.resolveEffectiveWasRunning(
                serverRunning = false,
                currentlySwitching = true,
                previousWasRunning = false
            )
        )
    }

    @Test
    fun guardsFinalizationByActiveGeneration() {
        assertTrue(ProtocolSwitchPolicy.shouldFinalizeSwitch(activeGeneration = 2L, jobGeneration = 2L))
        assertFalse(ProtocolSwitchPolicy.shouldFinalizeSwitch(activeGeneration = 2L, jobGeneration = 1L))
    }

    @Test
    fun resolvesTargetModeFromExplicitPendingOrPersisted() {
        assertEquals(
            ProxyMode.SOCKS5,
            ProtocolSwitchPolicy.resolveTargetMode(
                persistedMode = ProxyMode.MTPROTO,
                pendingTarget = ProxyMode.SOCKS5,
                requestedTarget = ProxyMode.SOCKS5
            )
        )
        assertEquals(
            ProxyMode.MTPROTO,
            ProtocolSwitchPolicy.resolveTargetMode(
                persistedMode = ProxyMode.MTPROTO,
                pendingTarget = ProxyMode.SOCKS5,
                requestedTarget = null
            )
        )
        assertEquals(
            ProxyMode.SOCKS5,
            ProtocolSwitchPolicy.resolveTargetMode(
                persistedMode = ProxyMode.MTPROTO,
                pendingTarget = null,
                requestedTarget = null
            )
        )
    }
}
