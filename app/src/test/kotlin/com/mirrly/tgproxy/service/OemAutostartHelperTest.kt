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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OemAutostartHelperTest {

    @Test
    fun detectsVivoFuntouchOs13Device() {
        val props = mapOf("ro.vivo.os.name" to "Funtouch")
        val profile = OemAutostartHelper.detectDeviceProfile(
            manufacturer = "vivo",
            brand = "vivo",
            model = "V2058",
            display = "TP1A.220624.014 release-keys",
            androidRelease = "13",
            sdkInt = 33,
            readProp = { props[it].orEmpty() }
        )
        assertEquals(OemFamily.VIVO, profile.oemFamily)
        assertEquals("Funtouch OS", profile.firmwareName)
        assertEquals("Funtouch OS · Vivo", profile.firmwareLabel)
        assertEquals("Vivo V2058", profile.deviceDisplayName)
        assertEquals("Vivo V2058 · Funtouch OS · Android 13", profile.deviceSummary)
        assertEquals(BackgroundRestrictionLevel.AGGRESSIVE, profile.aggressiveness)
        assertTrue(profile.requiresOemStartupStep)
        assertTrue(profile.hasSeparateBackgroundPowerAction)
        assertTrue(profile.recommendsCpuAntiFreeze)
        assertTrue(profile.recommendsAlarmClockWatchdog)
        assertTrue(profile.recommendsTrafficPulse)
        assertTrue(profile.recommendsRecentsLock)
        assertTrue(profile.recommendsDisableUnusedAppPause)
    }

    @Test
    fun detectsVivoOriginOsWhenPropMatches() {
        val props = mapOf("ro.vivo.os.name" to "OriginOS")
        val profile = OemAutostartHelper.detectDeviceProfile(
            manufacturer = "vivo",
            brand = "iQOO",
            model = "iQOO Neo9",
            display = "PD2338_A_14.0",
            androidRelease = "14",
            sdkInt = 34,
            readProp = { props[it].orEmpty() }
        )
        assertEquals(OemFamily.VIVO, profile.oemFamily)
        assertEquals("OriginOS", profile.firmwareName)
        assertEquals("OriginOS · iQOO", profile.firmwareLabel)
        assertEquals("iQOO Neo9", profile.deviceDisplayName)
    }

    @Test
    fun detectsXiaomiHyperOsAndMiui() {
        val hyper = OemAutostartHelper.detectDeviceProfile(
            manufacturer = "Xiaomi",
            brand = "Redmi",
            model = "23049PCD8G",
            display = "UKQ1.230804.001",
            androidRelease = "14",
            sdkInt = 34,
            readProp = { key -> if (key == "ro.mi.os.version.name") "OS1.0" else "" }
        )
        assertEquals(OemFamily.XIAOMI, hyper.oemFamily)
        assertEquals("HyperOS", hyper.firmwareName)
        assertEquals("HyperOS · Redmi", hyper.firmwareLabel)
        assertTrue(hyper.hasSeparateBackgroundPowerAction)
        assertTrue(hyper.recommendsCpuAntiFreeze)

        val miui = OemAutostartHelper.detectDeviceProfile(
            manufacturer = "Xiaomi",
            brand = "POCO",
            model = "M2102J20SG",
            display = "RKQ1.200826.002",
            androidRelease = "11",
            sdkInt = 30
        )
        assertEquals(OemFamily.XIAOMI, miui.oemFamily)
        assertEquals("MIUI", miui.firmwareName)
        assertEquals("MIUI · POCO", miui.firmwareLabel)
    }

    @Test
    fun detectsHonorMagicOsAndHuaweiEmui() {
        val honor = OemAutostartHelper.detectDeviceProfile(
            manufacturer = "HONOR",
            brand = "HONOR",
            model = "ALI-NX1",
            display = "MagicOS 8.0",
            androidRelease = "14",
            sdkInt = 34
        )
        assertEquals(OemFamily.HONOR_HUAWEI, honor.oemFamily)
        assertEquals("MagicOS", honor.firmwareName)
        assertEquals("MagicOS · Honor", honor.firmwareLabel)
        assertFalse(honor.hasSeparateBackgroundPowerAction)
        assertTrue(honor.recommendsCpuAntiFreeze)

        val huawei = OemAutostartHelper.detectDeviceProfile(
            manufacturer = "HUAWEI",
            brand = "HUAWEI",
            model = "ELS-NX9",
            display = "EMUI 12",
            androidRelease = "10",
            sdkInt = 29
        )
        assertEquals(OemFamily.HONOR_HUAWEI, huawei.oemFamily)
        assertEquals("EMUI", huawei.firmwareName)
        assertEquals("EMUI · Huawei", huawei.firmwareLabel)
        assertFalse(huawei.recommendsDisableUnusedAppPause)
    }

    @Test
    fun detectsOppoRealmeOnePlus() {
        val oppo = OemAutostartHelper.detectDeviceProfile(
            manufacturer = "OPPO",
            brand = "OPPO",
            model = "CPH2449",
            display = "TP1A.220905.001",
            androidRelease = "13",
            sdkInt = 33
        )
        assertEquals(OemFamily.OPPO_REALME_ONEPLUS, oppo.oemFamily)
        assertEquals("ColorOS", oppo.firmwareName)
        assertEquals("ColorOS · Oppo", oppo.firmwareLabel)
        assertTrue(oppo.hasSeparateBackgroundPowerAction)

        val realme = OemAutostartHelper.detectDeviceProfile(
            manufacturer = "realme",
            brand = "realme",
            model = "RMX3840",
            display = "UKQ1",
            androidRelease = "14",
            sdkInt = 34
        )
        assertEquals("Realme UI", realme.firmwareName)
        assertEquals("Realme UI · Realme", realme.firmwareLabel)

        val oneplus = OemAutostartHelper.detectDeviceProfile(
            manufacturer = "OnePlus",
            brand = "OnePlus",
            model = "CPH2581",
            display = "UKQ1",
            androidRelease = "14",
            sdkInt = 34
        )
        assertEquals("OxygenOS", oneplus.firmwareName)
        assertEquals("OxygenOS · OnePlus", oneplus.firmwareLabel)
    }

    @Test
    fun detectsSamsungOneUiAsModerate() {
        val samsung = OemAutostartHelper.detectDeviceProfile(
            manufacturer = "samsung",
            brand = "samsung",
            model = "SM-S918B",
            display = "UP1A.231005.007",
            androidRelease = "14",
            sdkInt = 34
        )
        assertEquals(OemFamily.SAMSUNG, samsung.oemFamily)
        assertEquals("One UI", samsung.firmwareName)
        assertEquals("One UI · Samsung", samsung.firmwareLabel)
        assertEquals("Samsung SM-S918B", samsung.deviceDisplayName)
        assertEquals(BackgroundRestrictionLevel.MODERATE, samsung.aggressiveness)
        assertTrue(samsung.requiresOemStartupStep)
        assertTrue(samsung.hasSeparateBackgroundPowerAction)
        assertFalse(samsung.recommendsCpuAntiFreeze)
        assertTrue(samsung.recommendsAlarmClockWatchdog)
        assertTrue(samsung.recommendsTrafficPulse)
        assertFalse(samsung.recommendsRecentsLock)
    }

    @Test
    fun detectsTranssionDevices() {
        val tecno = OemAutostartHelper.detectDeviceProfile(
            manufacturer = "TECNO",
            brand = "TECNO",
            model = "TECNO CK7n",
            display = "TP1A",
            androidRelease = "13",
            sdkInt = 33
        )
        assertEquals(OemFamily.TRANSSION, tecno.oemFamily)
        assertEquals("HiOS", tecno.firmwareName)
        assertEquals("HiOS · Tecno", tecno.firmwareLabel)
        assertEquals("TECNO CK7n", tecno.deviceDisplayName)
        assertEquals(BackgroundRestrictionLevel.AGGRESSIVE, tecno.aggressiveness)
        assertTrue(tecno.hasSeparateBackgroundPowerAction)

        val infinix = OemAutostartHelper.detectDeviceProfile(
            manufacturer = "Infinix",
            brand = "Infinix",
            model = "X6833B",
            display = "TP1A",
            androidRelease = "13",
            sdkInt = 33
        )
        assertEquals("XOS", infinix.firmwareName)
        assertEquals("XOS · Infinix", infinix.firmwareLabel)
    }

    @Test
    fun detectsStockAndroidAsStandard() {
        val pixel = OemAutostartHelper.detectDeviceProfile(
            manufacturer = "Google",
            brand = "google",
            model = "Pixel 8",
            display = "AP1A.240405.002",
            androidRelease = "14",
            sdkInt = 34
        )
        assertEquals(OemFamily.OTHER, pixel.oemFamily)
        assertEquals("Android", pixel.firmwareName)
        assertEquals("Google Pixel 8 · Android 14", pixel.deviceSummary)
        assertEquals(BackgroundRestrictionLevel.STANDARD, pixel.aggressiveness)
        assertFalse(pixel.requiresOemStartupStep)
        assertFalse(pixel.hasSeparateBackgroundPowerAction)
        assertFalse(pixel.recommendsCpuAntiFreeze)
        assertTrue(pixel.recommendsAlarmClockWatchdog)
        assertFalse(pixel.recommendsTrafficPulse)
    }
}
