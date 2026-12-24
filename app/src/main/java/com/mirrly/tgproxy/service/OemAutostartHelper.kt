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

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.mirrly.tgproxy.core.AppLogger

/**
 * Утилита прямого вызова системных менеджеров автозапуска и снятия
 * ограничений энергосбережения для агрессивных OEM-оболочек:
 * - MagicOS (Honor)
 * - EMUI (Huawei)
 * - HyperOS / MIUI (Xiaomi / Redmi / POCO)
 * - ColorOS / Realme UI / OxygenOS (Oppo / Realme / OnePlus)
 * - OriginOS / Funtouch OS (Vivo / iQOO)
 * - One UI (Samsung)
 */
enum class OemFamily {
    HONOR_HUAWEI,
    XIAOMI,
    OPPO_REALME_ONEPLUS,
    VIVO,
    SAMSUNG,
    TRANSSION,
    OTHER
}

enum class BackgroundRestrictionLevel {
    AGGRESSIVE,
    MODERATE,
    STANDARD
}

data class DeviceBackgroundProfile(
    val oemFamily: OemFamily,
    val firmwareName: String,
    val firmwareLabel: String,
    val deviceDisplayName: String,
    val androidRelease: String,
    val sdkInt: Int,
    val aggressiveness: BackgroundRestrictionLevel,
    val requiresOemStartupStep: Boolean,
    val hasSeparateBackgroundPowerAction: Boolean,
    val recommendsCpuAntiFreeze: Boolean,
    val recommendsAlarmClockWatchdog: Boolean,
    val recommendsTrafficPulse: Boolean,
    val recommendsRecentsLock: Boolean,
    val recommendsDisableUnusedAppPause: Boolean
) {
    val deviceSummary: String
        get() = buildString {
            if (deviceDisplayName.isNotBlank()) {
                append(deviceDisplayName)
                append(" · ")
            }
            if (firmwareName.isNotBlank() && !firmwareName.equals("Android", ignoreCase = true)) {
                append(firmwareName)
                append(" · ")
            }
            append("Android ")
            append(androidRelease.ifBlank { sdkInt.toString() })
        }
}

object OemAutostartHelper {
    private const val TAG = "OemAutostartHelper"

    private fun readSystemProperty(key: String): String {
        return try {
            val clazz = Class.forName("android.os.SystemProperties")
            val getMethod = clazz.getMethod("get", String::class.java, String::class.java)
            (getMethod.invoke(null, key, "") as? String).orEmpty().trim()
        } catch (_: Throwable) {
            ""
        }
    }

    private fun formatVendorDisplay(vendor: String): String {
        val trimmed = vendor.trim()
        if (trimmed.isEmpty()) return ""
        return trimmed.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase() else ch.toString()
        }
    }

    private fun buildDeviceDisplayName(manufacturer: String, brand: String, model: String): String {
        val cleanModel = model.trim()
        val cleanBrand = brand.trim()
        val cleanManufacturer = manufacturer.trim()
        val vendor = cleanBrand.ifBlank { cleanManufacturer }
        if (cleanModel.isEmpty()) return formatVendorDisplay(vendor)
        val startsWithBrand = cleanBrand.isNotEmpty() && cleanModel.startsWith(cleanBrand, ignoreCase = true)
        val startsWithManufacturer = cleanManufacturer.isNotEmpty() &&
            cleanModel.startsWith(cleanManufacturer, ignoreCase = true)
        if (startsWithBrand || startsWithManufacturer || vendor.isEmpty()) {
            return cleanModel
        }
        return "${formatVendorDisplay(vendor)} $cleanModel"
    }

    internal fun detectDeviceProfile(
        manufacturer: String,
        brand: String,
        model: String,
        display: String,
        androidRelease: String,
        sdkInt: Int,
        readProp: (String) -> String = { "" }
    ): DeviceBackgroundProfile {
        val m = manufacturer.lowercase().trim()
        val b = brand.lowercase().trim()
        val combined = "$m $b"
        val displayLower = display.lowercase()

        val oemFamily = when {
            combined.contains("honor") || combined.contains("huawei") -> OemFamily.HONOR_HUAWEI
            combined.contains("xiaomi") || combined.contains("redmi") || combined.contains("poco") -> OemFamily.XIAOMI
            combined.contains("oppo") || combined.contains("realme") || combined.contains("oneplus") ->
                OemFamily.OPPO_REALME_ONEPLUS
            combined.contains("vivo") || combined.contains("iqoo") -> OemFamily.VIVO
            combined.contains("samsung") -> OemFamily.SAMSUNG
            combined.contains("tecno") || combined.contains("infinix") ||
                combined.contains("itel") || combined.contains("transsion") -> OemFamily.TRANSSION
            else -> OemFamily.OTHER
        }

        val (firmwareName, firmwareLabel) = when (oemFamily) {
            OemFamily.VIVO -> {
                val vivoOsName = readProp("ro.vivo.os.name")
                val vivoDisplay = readProp("ro.vivo.os.build.display.id")
                val vivoProductVer = readProp("ro.vivo.product.version")
                val isOrigin = listOf(vivoOsName, vivoDisplay, vivoProductVer, display)
                    .any { it.contains("origin", ignoreCase = true) }
                val fw = if (isOrigin) "OriginOS" else "Funtouch OS"
                val vendor = if (combined.contains("iqoo")) "iQOO" else "Vivo"
                fw to "$fw · $vendor"
            }
            OemFamily.XIAOMI -> {
                val hyperVer = readProp("ro.mi.os.version.name")
                val fw = if (hyperVer.isNotBlank() || displayLower.contains("hyperos")) "HyperOS" else "MIUI"
                val vendor = when {
                    combined.contains("poco") -> "POCO"
                    combined.contains("redmi") -> "Redmi"
                    else -> "Xiaomi"
                }
                fw to "$fw · $vendor"
            }
            OemFamily.HONOR_HUAWEI -> {
                val magicVer = readProp("msc.config.magic.version").ifBlank { readProp("ro.build.version.magic") }
                val isHonor = b.contains("honor") || m.contains("honor") || magicVer.isNotBlank()
                if (isHonor) "MagicOS" to "MagicOS · Honor" else "EMUI" to "EMUI · Huawei"
            }
            OemFamily.OPPO_REALME_ONEPLUS -> {
                when {
                    combined.contains("oneplus") -> "OxygenOS" to "OxygenOS · OnePlus"
                    combined.contains("realme") -> "Realme UI" to "Realme UI · Realme"
                    else -> "ColorOS" to "ColorOS · Oppo"
                }
            }
            OemFamily.SAMSUNG -> "One UI" to "One UI · Samsung"
            OemFamily.TRANSSION -> {
                when {
                    combined.contains("infinix") -> "XOS" to "XOS · Infinix"
                    combined.contains("itel") -> "itel OS" to "itel OS · itel"
                    else -> "HiOS" to "HiOS · Tecno"
                }
            }
            OemFamily.OTHER -> "Android" to "Android"
        }

        val aggressiveness = when (oemFamily) {
            OemFamily.HONOR_HUAWEI,
            OemFamily.XIAOMI,
            OemFamily.OPPO_REALME_ONEPLUS,
            OemFamily.VIVO,
            OemFamily.TRANSSION -> BackgroundRestrictionLevel.AGGRESSIVE
            OemFamily.SAMSUNG -> BackgroundRestrictionLevel.MODERATE
            OemFamily.OTHER -> BackgroundRestrictionLevel.STANDARD
        }

        return DeviceBackgroundProfile(
            oemFamily = oemFamily,
            firmwareName = firmwareName,
            firmwareLabel = firmwareLabel,
            deviceDisplayName = buildDeviceDisplayName(manufacturer, brand, model),
            androidRelease = androidRelease.trim(),
            sdkInt = sdkInt,
            aggressiveness = aggressiveness,
            requiresOemStartupStep = aggressiveness != BackgroundRestrictionLevel.STANDARD,
            hasSeparateBackgroundPowerAction = oemFamily in setOf(
                OemFamily.VIVO,
                OemFamily.XIAOMI,
                OemFamily.OPPO_REALME_ONEPLUS,
                OemFamily.SAMSUNG,
                OemFamily.TRANSSION
            ),
            recommendsCpuAntiFreeze = aggressiveness == BackgroundRestrictionLevel.AGGRESSIVE,
            recommendsAlarmClockWatchdog = aggressiveness != BackgroundRestrictionLevel.STANDARD || sdkInt >= 34,
            recommendsTrafficPulse = aggressiveness != BackgroundRestrictionLevel.STANDARD,
            recommendsRecentsLock = aggressiveness == BackgroundRestrictionLevel.AGGRESSIVE,
            recommendsDisableUnusedAppPause = sdkInt >= 30
        )
    }

    fun getDeviceProfile(): DeviceBackgroundProfile {
        return detectDeviceProfile(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            display = Build.DISPLAY.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            readProp = ::readSystemProperty
        )
    }

    fun getOemFamily(): OemFamily = getDeviceProfile().oemFamily

    fun getOemBrandName(): String = getDeviceProfile().firmwareLabel

    fun isOemAutostartSupported(): Boolean = getDeviceProfile().requiresOemStartupStep

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun requestIgnoreBatteryOptimizations(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return true
        } catch (e: Exception) {
            AppLogger.w(TAG, "Direct ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS failed: ${e.message}")
            try {
                val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                return true
            } catch (fallbackEx: Exception) {
                AppLogger.e(TAG, "Fallback ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS failed: ${fallbackEx.message}")
                return false
            }
        }
    }

    private fun launchFirstMatchingCandidate(context: Context, candidates: List<Intent>): Boolean {
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val matches = context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                if (matches.isNotEmpty()) {
                    context.startActivity(intent)
                    AppLogger.i(TAG, "Launched OEM settings activity: ${intent.component}")
                    return true
                }
            } catch (e: Exception) {
                AppLogger.d(TAG, "Failed candidate ${intent.component}: ${e.message}")
            }
        }
        return false
    }

    fun openAppDetailsSettings(context: Context): Boolean {
        return try {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
            true
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to open application details settings: ${e.message}")
            false
        }
    }

    fun openAutostartSettings(context: Context): Boolean {
        val profile = getDeviceProfile()
        if (profile.oemFamily == OemFamily.SAMSUNG) {
            return openBackgroundPowerSettings(context)
        }

        val m = Build.MANUFACTURER.lowercase()
        val candidates = mutableListOf<Intent>()

        if (m.contains("honor")) {
            candidates.add(Intent().setComponent(ComponentName("com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.hihonor.systemmanager", "com.hihonor.systemmanager.appcontrol.activity.StartupAppControlActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.hihonor.systemmanager", "com.hihonor.systemmanager.optimize.process.ProtectActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity")))
        }
        if (m.contains("huawei")) {
            candidates.add(Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity")))
        }
        if (m.contains("xiaomi") || m.contains("redmi") || m.contains("poco")) {
            candidates.add(Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsContainerManagementActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")))
        }
        if (m.contains("oppo") || m.contains("realme") || m.contains("oneplus")) {
            candidates.add(Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity")))
        }
        if (m.contains("vivo") || m.contains("iqoo")) {
            candidates.add(Intent().setComponent(ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager")))
            candidates.add(Intent().setComponent(ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity")))
        }
        if (profile.oemFamily == OemFamily.TRANSSION) {
            candidates.add(Intent().setComponent(ComponentName("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity")))
            candidates.add(Intent().setComponent(ComponentName("com.transsion.phonemaster", "com.transsion.phonemaster.module.autostart.AutoStartActivity")))
        }

        if (launchFirstMatchingCandidate(context, candidates)) {
            return true
        }
        return openAppDetailsSettings(context)
    }

    fun openBackgroundPowerSettings(context: Context): Boolean {
        val profile = getDeviceProfile()
        val appLabel = try {
            context.applicationInfo.loadLabel(context.packageManager).toString()
        } catch (_: Exception) {
            context.packageName
        }

        val candidates = when (profile.oemFamily) {
            OemFamily.VIVO -> listOf(
                Intent().setComponent(ComponentName("com.vivo.abe", "com.vivo.applicationbehaviorengine.ui.ExcessivePowerManagerActivity")),
                Intent().setComponent(ComponentName("com.iqoo.powersaving", "com.iqoo.powersaving.PowerSavingManagerActivity")),
                Intent().setComponent(ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"))
            )
            OemFamily.XIAOMI -> listOf(
                Intent().setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")).apply {
                    putExtra("package_name", context.packageName)
                    putExtra("package_label", appLabel)
                },
                Intent().setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsContainerManagementActivity"))
            )
            OemFamily.OPPO_REALME_ONEPLUS -> listOf(
                Intent().setComponent(ComponentName("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity")),
                Intent().setComponent(ComponentName("com.coloros.oppoguardelf", "com.coloros.powermanager.fuelgaue.PowerUsageModelActivity"))
            )
            OemFamily.SAMSUNG -> listOf(
                Intent().setComponent(ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity")),
                Intent().setComponent(ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity")),
                Intent().setComponent(ComponentName("com.samsung.android.sm", "com.samsung.android.sm.battery.ui.BatteryActivity"))
            )
            OemFamily.TRANSSION -> listOf(
                Intent().setComponent(ComponentName("com.transsion.phonemaster", "com.cyin.himgr.powersaving.PowerSavingActivity"))
            )
            OemFamily.HONOR_HUAWEI -> return openAutostartSettings(context)
            OemFamily.OTHER -> emptyList()
        }

        if (launchFirstMatchingCandidate(context, candidates)) {
            return true
        }
        return openAppDetailsSettings(context)
    }
}
