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

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.mirrly.tgproxy.core.AppLogger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ProcessExitRecord(
    val timestampMs: Long,
    val pid: Int,
    val processName: String,
    val reason: Int,
    val status: Int,
    val importance: Int,
    val pssKb: Long,
    val rssKb: Long,
    val description: String
)

/**
 * Records historical OS process exit reasons (Android 11+ / API 30+) at cold start
 * so silent SIGKILL / OEM power-manager terminations appear in logs and diagnostics.
 */
object ProcessExitTracker {

    private const val TAG = "ProcessExitTracker"
    private const val PREFS_NAME = "mirrly_process_exit_prefs"
    private const val KEY_LAST_LOGGED_EXIT_TS = "last_logged_exit_ts"
    private const val MAX_RECORDS = 5

    // AOSP ApplicationExitInfo.REASON_* constants (1..16) for pure JVM testability
    const val REASON_EXIT_SELF = 1
    const val REASON_SIGNALED = 2
    const val REASON_LOW_MEMORY = 3
    const val REASON_CRASH = 4
    const val REASON_CRASH_NATIVE = 5
    const val REASON_ANR = 6
    const val REASON_INITIALIZATION_FAILURE = 7
    const val REASON_PERMISSION_CHANGE = 8
    const val REASON_EXCESSIVE_RESOURCE_USAGE = 9
    const val REASON_USER_REQUESTED = 10
    const val REASON_USER_STOPPED = 11
    const val REASON_DEPENDENCY_DIED = 12
    const val REASON_OTHER = 13
    const val REASON_FREEZER = 14
    const val REASON_PACKAGE_STATE_CHANGE = 15
    const val REASON_PACKAGE_UPDATED = 16

    @Volatile
    var recentExits: List<ProcessExitRecord> = emptyList()
        private set

    fun formatReasonName(reason: Int): String = when (reason) {
        REASON_EXIT_SELF -> "EXIT_SELF"
        REASON_SIGNALED -> "SIGNALED"
        REASON_LOW_MEMORY -> "LOW_MEMORY"
        REASON_CRASH -> "CRASH"
        REASON_CRASH_NATIVE -> "CRASH_NATIVE"
        REASON_ANR -> "ANR"
        REASON_INITIALIZATION_FAILURE -> "INITIALIZATION_FAILURE"
        REASON_PERMISSION_CHANGE -> "PERMISSION_CHANGE"
        REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
        REASON_USER_REQUESTED -> "USER_REQUESTED"
        REASON_USER_STOPPED -> "USER_STOPPED"
        REASON_DEPENDENCY_DIED -> "DEPENDENCY_DIED"
        REASON_OTHER -> "OTHER"
        REASON_FREEZER -> "FREEZER"
        REASON_PACKAGE_STATE_CHANGE -> "PACKAGE_STATE_CHANGE"
        REASON_PACKAGE_UPDATED -> "PACKAGE_UPDATED"
        else -> "UNKNOWN($reason)"
    }

    fun formatImportanceName(importance: Int): String = when (importance) {
        100 -> "FOREGROUND"
        125 -> "FOREGROUND_SERVICE"
        200 -> "VISIBLE"
        230 -> "PERCEPTIBLE"
        300 -> "SERVICE"
        325 -> "TOP_SLEEPING"
        350 -> "CANT_SAVE_STATE"
        400 -> "CACHED"
        1000 -> "GONE"
        else -> importance.toString()
    }

    fun isAbnormalExit(reason: Int): Boolean =
        reason != REASON_EXIT_SELF && reason != REASON_PACKAGE_UPDATED

    fun formatExitLine(record: ProcessExitRecord): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val formattedTime = dateFormat.format(Date(record.timestampMs))
        val reasonName = formatReasonName(record.reason)
        val importanceName = formatImportanceName(record.importance)
        val pssMb = record.pssKb / 1024L
        val rssMb = record.rssKb / 1024L
        val cleanDesc = AppLogger.sanitizeLogMessage(
            record.description
                .replace('\n', ' ')
                .replace('\r', ' ')
                .trim()
        ).take(240)

        return buildString {
            append(formattedTime)
            append(" | reason=").append(reasonName).append("(").append(record.reason).append(")")
            append(" | status=").append(record.status)
            append(" | importance=").append(importanceName).append("(").append(record.importance).append(")")
            append(" | pss=").append(pssMb).append("MB rss=").append(rssMb).append("MB")
            if (cleanDesc.isNotBlank()) {
                append(" | desc=").append(cleanDesc)
            }
        }
    }

    fun recordStartupExitReasons(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        try {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
            val rawInfos = activityManager.getHistoricalProcessExitReasons(context.packageName, 0, MAX_RECORDS)
            val records = rawInfos.map { info ->
                ProcessExitRecord(
                    timestampMs = info.timestamp,
                    pid = info.pid,
                    processName = info.processName.orEmpty(),
                    reason = info.reason,
                    status = info.status,
                    importance = info.importance,
                    pssKb = info.pss,
                    rssKb = info.rss,
                    description = info.description.orEmpty()
                )
            }
            recentExits = records
            if (records.isEmpty()) return

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val lastLoggedTs = prefs.getLong(KEY_LAST_LOGGED_EXIT_TS, 0L)
            val unseen = records
                .filter { it.timestampMs > lastLoggedTs }
                .sortedBy { it.timestampMs }

            if (unseen.isEmpty()) return

            for (rec in unseen) {
                val line = formatExitLine(rec)
                if (isAbnormalExit(rec.reason)) {
                    AppLogger.w(TAG, "Previous process terminated: $line")
                } else {
                    AppLogger.i(TAG, "Previous process exit: $line")
                }
            }

            val newestTs = unseen.maxOf { it.timestampMs }
            prefs.edit().putLong(KEY_LAST_LOGGED_EXIT_TS, newestTs).apply()
        } catch (_: Throwable) {
        }
    }

    fun getRecentExitsSnapshot(limit: Int = 3): List<ProcessExitRecord> =
        if (limit <= 0) emptyList() else recentExits.take(limit)
}
