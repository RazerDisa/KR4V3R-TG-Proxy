package com.mirrly.tgproxy.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.InterruptedIOException
import java.net.SocketException
import java.net.SocketTimeoutException

class UpdateDownloaderHelperTest {

    @Test
    fun sanitizeApkCacheFileName_producesCleanAsciiWithoutBracketsOrSpaces() {
        assertEquals(
            "mirrly_update_v37.apk",
            UpdateDownloader.sanitizeApkCacheFileName("MTGP [2.1.7+37] [arm64-v8a].apk", 37)
        )
        assertEquals(
            "mirrly_update_2_1_7_beta.apk",
            UpdateDownloader.sanitizeApkCacheFileName("../2.1.7+beta ", null)
        )
        assertEquals(
            "mirrly_update_latest.apk",
            UpdateDownloader.sanitizeApkCacheFileName("   ", null)
        )
        val generated = UpdateDownloader.sanitizeApkCacheFileName("foo/bar [1+2].apk", null)
        assertFalse(generated.contains("/"))
        assertFalse(generated.contains("["))
        assertFalse(generated.contains("]"))
        assertFalse(generated.contains("+"))
        assertFalse(generated.contains(" "))
        assertFalse(generated.contains(".."))
    }

    @Test
    fun isDownloadComplete_rejectsTruncatedOrEmptyStreams() {
        assertFalse(UpdateDownloader.isDownloadComplete(totalBytes = 1000L, downloadedBytes = 0L))
        assertFalse(UpdateDownloader.isDownloadComplete(totalBytes = 1000L, downloadedBytes = 999L))
        assertFalse(UpdateDownloader.isDownloadComplete(totalBytes = 1000L, downloadedBytes = 1001L))
        assertTrue(UpdateDownloader.isDownloadComplete(totalBytes = 1000L, downloadedBytes = 1000L))
        assertTrue(UpdateDownloader.isDownloadComplete(totalBytes = -1L, downloadedBytes = 12345L))
    }

    @Test
    fun isUserCancellationError_doesNotSwallowSocketTimeoutException() {
        assertFalse(UpdateDownloader.isUserCancellationError(false, SocketTimeoutException("timeout")))
        assertFalse(UpdateDownloader.isUserCancellationError(false, InterruptedIOException("read failed")))
        assertFalse(UpdateDownloader.isUserCancellationError(false, SocketException("Socket closed")))
        assertTrue(UpdateDownloader.isUserCancellationError(true, SocketTimeoutException("timeout")))
        assertTrue(UpdateDownloader.isUserCancellationError(true, SocketException("Socket closed")))
        assertTrue(UpdateDownloader.isUserCancellationError(false, Exception("Canceled")))
    }

    @Test
    fun shouldDeleteCachedApkOnInit_preservesValidPendingApkAcrossProcessKill() {
        // Fresh update APK (38 > 37) kept across process death while granting Unknown Sources
        assertFalse(
            UpdateDownloader.shouldDeleteCachedApkOnInit(
                fileVersionCode = 38L,
                installedVersionCode = 37L,
                fileAgeMs = 5 * 60_000L,
                isPartFile = false,
                wipeAll = false
            )
        )
        // Fresh reinstall APK (37 == 37) kept
        assertFalse(
            UpdateDownloader.shouldDeleteCachedApkOnInit(
                fileVersionCode = 37L,
                installedVersionCode = 37L,
                fileAgeMs = 5 * 60_000L,
                isPartFile = false,
                wipeAll = false
            )
        )
        // Obsolete APK (36 < 37) deleted
        assertTrue(
            UpdateDownloader.shouldDeleteCachedApkOnInit(
                fileVersionCode = 36L,
                installedVersionCode = 37L,
                fileAgeMs = 60_000L,
                isPartFile = false,
                wipeAll = false
            )
        )
        // Expired APK (>24h) deleted
        assertTrue(
            UpdateDownloader.shouldDeleteCachedApkOnInit(
                fileVersionCode = 38L,
                installedVersionCode = 37L,
                fileAgeMs = 25 * 60 * 60_000L,
                isPartFile = false,
                wipeAll = false
            )
        )
        // App upgrade wipes all cached APKs
        assertTrue(
            UpdateDownloader.shouldDeleteCachedApkOnInit(
                fileVersionCode = 38L,
                installedVersionCode = 37L,
                fileAgeMs = 1_000L,
                isPartFile = false,
                wipeAll = true
            )
        )
    }
}
