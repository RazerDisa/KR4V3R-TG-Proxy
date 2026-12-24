/*
 * Mirrly TG Proxy - Native MTProto & Cloudflare WebSocket Proxy for Android
 * Copyright (C) 2026 R1Xern (Mirrly Dev)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.mirrly.tgproxy.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class MirrlyEcosystemCatalogTest {

    private fun locateResFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app", relativePath),
            File("..", relativePath),
            File("../app", relativePath)
        )
        return candidates.firstOrNull { it.exists() }
            ?: throw IllegalStateException("Resource file not found: $relativePath")
    }

    private fun parseStringsXml(file: File): Map<String, String> {
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val doc = builder.parse(file)
        val nodes = doc.getElementsByTagName("string")
        val result = mutableMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val node = nodes.item(i) as Element
            result[node.getAttribute("name")] = node.textContent
        }
        return result
    }

    @Test
    fun onlyPcOnlyAppsShowSendToPcAction() {
        for (item in ECO_PROJECTS) {
            if (item.isDesktopTarget && !item.isAndroidTarget) {
                assertEquals(
                    "PC-only project '${item.id}' should offer SEND_TO_PC",
                    EcoActionMode.SEND_TO_PC,
                    item.shareMode
                )
            } else {
                assertEquals(
                    "Non-PC-only project '${item.id}' must offer SHARE_LINK, not SEND_TO_PC",
                    EcoActionMode.SHARE_LINK,
                    item.shareMode
                )
            }
        }

        val byId = ECO_PROJECTS.associateBy { it.id }
        assertEquals(EcoActionMode.SEND_TO_PC, byId.getValue("zapret").shareMode)
        assertEquals(EcoActionMode.SEND_TO_PC, byId.getValue("proxy").shareMode)
        assertEquals(EcoActionMode.SEND_TO_PC, byId.getValue("mirrly").shareMode)
        assertEquals(EcoActionMode.SHARE_LINK, byId.getValue("mirrlygram").shareMode)
        assertEquals(EcoActionMode.SHARE_LINK, byId.getValue("bench").shareMode)
        assertEquals(EcoActionMode.SHARE_LINK, byId.getValue("engine").shareMode)
    }

    @Test
    fun sectionsAndFiltersMatchTargetPlatforms() {
        val byId = ECO_PROJECTS.associateBy { it.id }
        assertEquals(EcoSection.PC, byId.getValue("mirrly").section)
        assertEquals(EcoSection.ANDROID, byId.getValue("mirrlygram").section)
        assertEquals(EcoSection.TOOLS, byId.getValue("bench").section)
        assertEquals(EcoSection.TOOLS, byId.getValue("engine").section)

        val pcIds = filterEcosystemProjects(EcoFilter.PC).map { it.id }
        assertEquals(listOf("zapret", "proxy", "mirrly", "bench"), pcIds)

        val androidIds = filterEcosystemProjects(EcoFilter.ANDROID).map { it.id }
        assertEquals(listOf("mirrlygram", "bench"), androidIds)

        assertEquals(ECO_PROJECTS.size, filterEcosystemProjects(EcoFilter.ALL).size)
    }

    @Test
    fun ecosystemStringsExistWithoutParenthesesOrMisleadingPcCapsule() {
        val requiredKeys = listOf(
            "home_apps_capsule",
            "ecosystem_title",
            "ecosystem_subtitle",
            "ecosystem_filter_all",
            "ecosystem_filter_pc",
            "ecosystem_filter_android",
            "ecosystem_section_pc",
            "ecosystem_section_android",
            "ecosystem_section_tools",
            "ecosystem_action_open",
            "ecosystem_action_send_pc",
            "ecosystem_action_share",
            "ecosystem_portal_btn",
            "ecosystem_share_chooser",
            "ecosystem_share_link_chooser",
            "ecosystem_desc_zapret",
            "ecosystem_desc_proxy",
            "ecosystem_desc_mirrlygram",
            "ecosystem_desc_mirrly",
            "ecosystem_desc_bench",
            "ecosystem_desc_engine"
        )
        val localeMaps = listOf(
            "ru" to parseStringsXml(locateResFile("src/main/res/values/strings.xml")),
            "en" to parseStringsXml(locateResFile("src/main/res/values-en/strings.xml")),
            "fa" to parseStringsXml(locateResFile("src/main/res/values-fa/strings.xml"))
        )

        for ((locale, strings) in localeMaps) {
            assertFalse(
                "Removed decorative badge key must not linger in locale '$locale'",
                strings.containsKey("ecosystem_badge_pc_hit")
            )
            val capsule = strings["home_apps_capsule"]
            assertNotNull("Missing home_apps_capsule in '$locale'", capsule)
            assertFalse(
                "home_apps_capsule in '$locale' must not claim PC-only: $capsule",
                capsule!!.contains("ПК") || capsule.contains("PC")
            )
            for (key in requiredKeys) {
                val value = strings[key]
                assertNotNull("Missing key '$key' in locale '$locale'", value)
                assertTrue("Key '$key' in locale '$locale' must not be blank", value!!.isNotBlank())
                assertFalse(
                    "Ecosystem string '$key' in locale '$locale' must not contain parentheses: $value",
                    value.contains('(') || value.contains(')')
                )
            }
        }
    }
}
