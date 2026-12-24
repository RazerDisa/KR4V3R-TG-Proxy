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
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessExitTrackerTest {

    @Test
    fun formatReasonNameMapsStandardExitReasonsAndUnknownFallback() {
        assertEquals("SIGNALED", ProcessExitTracker.formatReasonName(ProcessExitTracker.REASON_SIGNALED))
        assertEquals("LOW_MEMORY", ProcessExitTracker.formatReasonName(ProcessExitTracker.REASON_LOW_MEMORY))
        assertEquals("CRASH_NATIVE", ProcessExitTracker.formatReasonName(ProcessExitTracker.REASON_CRASH_NATIVE))
        assertEquals(
            "EXCESSIVE_RESOURCE_USAGE",
            ProcessExitTracker.formatReasonName(ProcessExitTracker.REASON_EXCESSIVE_RESOURCE_USAGE)
        )
        assertEquals("USER_REQUESTED", ProcessExitTracker.formatReasonName(ProcessExitTracker.REASON_USER_REQUESTED))
        assertEquals("FREEZER", ProcessExitTracker.formatReasonName(ProcessExitTracker.REASON_FREEZER))
        assertEquals("OTHER", ProcessExitTracker.formatReasonName(ProcessExitTracker.REASON_OTHER))
        assertEquals("UNKNOWN(99)", ProcessExitTracker.formatReasonName(99))
    }

    @Test
    fun isAbnormalExitDistinguishesExpectedExitsFromKillsAndCrashes() {
        assertFalse(ProcessExitTracker.isAbnormalExit(ProcessExitTracker.REASON_EXIT_SELF))
        assertFalse(ProcessExitTracker.isAbnormalExit(ProcessExitTracker.REASON_PACKAGE_UPDATED))

        assertTrue(ProcessExitTracker.isAbnormalExit(ProcessExitTracker.REASON_SIGNALED))
        assertTrue(ProcessExitTracker.isAbnormalExit(ProcessExitTracker.REASON_LOW_MEMORY))
        assertTrue(ProcessExitTracker.isAbnormalExit(ProcessExitTracker.REASON_CRASH))
        assertTrue(ProcessExitTracker.isAbnormalExit(ProcessExitTracker.REASON_CRASH_NATIVE))
        assertTrue(ProcessExitTracker.isAbnormalExit(ProcessExitTracker.REASON_PERMISSION_CHANGE))
        assertTrue(ProcessExitTracker.isAbnormalExit(ProcessExitTracker.REASON_EXCESSIVE_RESOURCE_USAGE))
        assertTrue(ProcessExitTracker.isAbnormalExit(ProcessExitTracker.REASON_USER_REQUESTED))
        assertTrue(ProcessExitTracker.isAbnormalExit(ProcessExitTracker.REASON_USER_STOPPED))
        assertTrue(ProcessExitTracker.isAbnormalExit(ProcessExitTracker.REASON_FREEZER))
        assertTrue(ProcessExitTracker.isAbnormalExit(ProcessExitTracker.REASON_OTHER))
    }

    @Test
    fun formatExitLineFormatsFieldsAndSanitizesSensitiveTokens() {
        val record = ProcessExitRecord(
            timestampMs = 1_765_937_638_000L,
            pid = 4321,
            processName = "com.mirrly.tgproxy",
            reason = ProcessExitTracker.REASON_EXCESSIVE_RESOURCE_USAGE,
            status = 9,
            importance = 125,
            pssKb = 48L * 1024L,
            rssKb = 92L * 1024L,
            description = "excessive cpu\nhttps://example.com/cb?code=secret123&state=xyz Bearer tok_abc"
        )

        val formatted = ProcessExitTracker.formatExitLine(record)

        assertTrue(formatted.contains("reason=EXCESSIVE_RESOURCE_USAGE(9)"))
        assertTrue(formatted.contains("status=9"))
        assertTrue(formatted.contains("importance=FOREGROUND_SERVICE(125)"))
        assertTrue(formatted.contains("pss=48MB rss=92MB"))
        assertTrue(formatted.contains("code=[REDACTED]"))
        assertTrue(formatted.contains("state=[REDACTED]"))
        assertTrue(formatted.contains("Bearer [REDACTED]"))
        assertFalse(formatted.contains("secret123"))
        assertFalse(formatted.contains("tok_abc"))
        assertFalse(formatted.contains("\n"))
    }

    @Test
    fun formatExitLineOmitsBlankDescription() {
        val record = ProcessExitRecord(
            timestampMs = 1_765_937_638_000L,
            pid = 100,
            processName = "com.mirrly.tgproxy",
            reason = ProcessExitTracker.REASON_SIGNALED,
            status = 9,
            importance = 230,
            pssKb = 10L * 1024L,
            rssKb = 20L * 1024L,
            description = "   "
        )

        val formatted = ProcessExitTracker.formatExitLine(record)

        assertTrue(formatted.contains("reason=SIGNALED(2)"))
        assertTrue(formatted.contains("importance=PERCEPTIBLE(230)"))
        assertFalse(formatted.contains(" | desc="))
    }
}
