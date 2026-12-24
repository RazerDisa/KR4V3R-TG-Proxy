/*
 * Mirrly TG Proxy - Native MTProto & Cloudflare WebSocket Proxy for Android
 * Copyright (C) 2026 R1Xern (Mirrly Dev)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.mirrly.tgproxy.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProxyResurrectionTest {

    @Test
    fun testActionConstants() {
        assertEquals("com.mirrly.tgproxy.ACTION_RESURRECT_PROXY", ProxyResurrectionManager.ACTION_RESURRECT_PROXY)
        assertEquals("com.mirrly.tgproxy.ACTION_WATCHDOG_HEARTBEAT", ProxyResurrectionManager.ACTION_WATCHDOG_HEARTBEAT)
    }

    @Test
    fun testWatchdogIntervalContract() {
        // Гарантируем, что интервал сторожевого пульса равен 15 минутам (900,000 мс)
        // для согласования с минимальным окном Doze / WorkManager
        assertEquals(15L * 60 * 1000L, ProxyResurrectionManager.WATCHDOG_INTERVAL_MS)
        assertTrue(ProxyResurrectionManager.WATCHDOG_INTERVAL_MS >= 15L * 60 * 1000L)
    }

    @Test
    fun testProxyResurrectionReceiverInstantiation() {
        val receiver = ProxyResurrectionReceiver()
        assertNotNull(receiver)
    }

    @Test
    fun testWorkerClassReflect() {
        val workerClass = ProxyResurrectionWorker::class.java
        assertNotNull(workerClass)
        assertEquals("com.mirrly.tgproxy.service.ProxyResurrectionWorker", workerClass.name)
    }

    @Test
    fun testAlarmStrategyRespectsUserDisableOverride() {
        assertEquals(
            ProxyResurrectionManager.WatchdogAlarmStrategy.ALARM_CLOCK,
            ProxyResurrectionManager.resolveAlarmStrategy(preferAlarmClock = true, canScheduleExact = true)
        )
        assertEquals(
            ProxyResurrectionManager.WatchdogAlarmStrategy.ALARM_CLOCK,
            ProxyResurrectionManager.resolveAlarmStrategy(preferAlarmClock = true, canScheduleExact = false)
        )
        assertEquals(
            ProxyResurrectionManager.WatchdogAlarmStrategy.EXACT_ALLOW_WHILE_IDLE,
            ProxyResurrectionManager.resolveAlarmStrategy(preferAlarmClock = false, canScheduleExact = true)
        )
        assertEquals(
            ProxyResurrectionManager.WatchdogAlarmStrategy.INEXACT_ALLOW_WHILE_IDLE,
            ProxyResurrectionManager.resolveAlarmStrategy(preferAlarmClock = false, canScheduleExact = false)
        )
    }

    @Test
    fun testIsSameBootSessionContract() {
        assertTrue(ProxyResurrectionManager.isSameBootSession(savedBootCount = 12, currentBootCount = 12))
        assertFalse(ProxyResurrectionManager.isSameBootSession(savedBootCount = 11, currentBootCount = 12))
        assertTrue(ProxyResurrectionManager.isSameBootSession(savedBootCount = -1, currentBootCount = 12))
        assertTrue(ProxyResurrectionManager.isSameBootSession(savedBootCount = 12, currentBootCount = -1))
    }

    @Test
    fun testShouldRecoverInterruptedFlagContract() {
        // Active in current boot and not yet running -> recover
        assertTrue(
            ProxyResurrectionManager.shouldRecoverInterruptedFlag(
                isMarkedActive = true,
                savedBootCount = 42,
                currentBootCount = 42,
                isAlreadyRunning = false,
                alreadyRequestedByAutostart = false
            )
        )
        // Unknown boot count (-1) falls back to recovery when active and not running
        assertTrue(
            ProxyResurrectionManager.shouldRecoverInterruptedFlag(
                isMarkedActive = true,
                savedBootCount = -1,
                currentBootCount = 42,
                isAlreadyRunning = false,
                alreadyRequestedByAutostart = false
            )
        )
        // Stale flag from previous OS boot -> do not recover
        assertFalse(
            ProxyResurrectionManager.shouldRecoverInterruptedFlag(
                isMarkedActive = true,
                savedBootCount = 41,
                currentBootCount = 42,
                isAlreadyRunning = false,
                alreadyRequestedByAutostart = false
            )
        )
        // Already running -> do not recover
        assertFalse(
            ProxyResurrectionManager.shouldRecoverInterruptedFlag(
                isMarkedActive = true,
                savedBootCount = 42,
                currentBootCount = 42,
                isAlreadyRunning = true,
                alreadyRequestedByAutostart = false
            )
        )
        // Already requested by autostart -> do not duplicate
        assertFalse(
            ProxyResurrectionManager.shouldRecoverInterruptedFlag(
                isMarkedActive = true,
                savedBootCount = 42,
                currentBootCount = 42,
                isAlreadyRunning = false,
                alreadyRequestedByAutostart = true
            )
        )
        // Intentionally stopped -> do not recover
        assertFalse(
            ProxyResurrectionManager.shouldRecoverInterruptedFlag(
                isMarkedActive = false,
                savedBootCount = 42,
                currentBootCount = 42,
                isAlreadyRunning = false,
                alreadyRequestedByAutostart = false
            )
        )
    }

    @Test
    fun testShouldSuppressVpnForExternalOwnerContract() {
        // Our VPN already running -> do not suppress
        assertFalse(
            ProxyResurrectionManager.shouldSuppressVpnForExternalOwner(
                isOurVpnRunning = true,
                hasVpnPermission = false,
                hasActiveVpnTransport = true
            )
        )
        // VPN permission missing (revoked by AdGuard / another VPN) -> suppress
        assertTrue(
            ProxyResurrectionManager.shouldSuppressVpnForExternalOwner(
                isOurVpnRunning = false,
                hasVpnPermission = false,
                hasActiveVpnTransport = false
            )
        )
        // Active external TRANSPORT_VPN even if prepare() transiently returned null -> suppress
        assertTrue(
            ProxyResurrectionManager.shouldSuppressVpnForExternalOwner(
                isOurVpnRunning = false,
                hasVpnPermission = true,
                hasActiveVpnTransport = true
            )
        )
        // No external VPN and permission granted -> allow
        assertFalse(
            ProxyResurrectionManager.shouldSuppressVpnForExternalOwner(
                isOurVpnRunning = false,
                hasVpnPermission = true,
                hasActiveVpnTransport = false
            )
        )
    }

    @Test
    fun testHasExternalVpnTransportDetectsSplitTunneledVpn() {
        // Our own VPN is running -> never report as external
        assertFalse(
            ProxyResurrectionManager.hasExternalVpnTransport(
                isOurVpnRunning = true,
                activeNetworkHasVpn = true,
                anyNetworkHasVpn = true
            )
        )
        // Split-tunneled VPN (e.g. Amnezia excluding Mirrly): activeNetwork is Wi-Fi/LTE, allNetworks has VPN
        assertTrue(
            ProxyResurrectionManager.hasExternalVpnTransport(
                isOurVpnRunning = false,
                activeNetworkHasVpn = false,
                anyNetworkHasVpn = true
            )
        )
        // Full-tunnel external VPN
        assertTrue(
            ProxyResurrectionManager.hasExternalVpnTransport(
                isOurVpnRunning = false,
                activeNetworkHasVpn = true,
                anyNetworkHasVpn = false
            )
        )
        // No VPN networks anywhere
        assertFalse(
            ProxyResurrectionManager.hasExternalVpnTransport(
                isOurVpnRunning = false,
                activeNetworkHasVpn = false,
                anyNetworkHasVpn = false
            )
        )
    }

    @Test
    fun testShouldBlockVpnStartRequiresUserConfirmationOverExternalVpn() {
        // Already active -> never block
        assertFalse(
            ProxyResurrectionManager.shouldBlockVpnStart(
                isAlreadyActive = true,
                hasVpnPermission = false,
                hasExternalVpn = true,
                userConfirmedReplace = false
            )
        )
        // Missing permission -> always block even if confirmed
        assertTrue(
            ProxyResurrectionManager.shouldBlockVpnStart(
                isAlreadyActive = false,
                hasVpnPermission = false,
                hasExternalVpn = false,
                userConfirmedReplace = true
            )
        )
        // External VPN active without user confirmation -> block
        assertTrue(
            ProxyResurrectionManager.shouldBlockVpnStart(
                isAlreadyActive = false,
                hasVpnPermission = true,
                hasExternalVpn = true,
                userConfirmedReplace = false
            )
        )
        // External VPN active WITH explicit user confirmation -> allow
        assertFalse(
            ProxyResurrectionManager.shouldBlockVpnStart(
                isAlreadyActive = false,
                hasVpnPermission = true,
                hasExternalVpn = true,
                userConfirmedReplace = true
            )
        )
        // No external VPN and permission granted -> allow without extra confirmation
        assertFalse(
            ProxyResurrectionManager.shouldBlockVpnStart(
                isAlreadyActive = false,
                hasVpnPermission = true,
                hasExternalVpn = false,
                userConfirmedReplace = false
            )
        )
    }
}
