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

package com.mirrly.tgproxy.ui

import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirrly.tgproxy.R
import com.mirrly.tgproxy.ui.icon.MirrlyIcon
import com.mirrly.tgproxy.ui.theme.AmoledBackground
import com.mirrly.tgproxy.ui.theme.AmoledBorder
import com.mirrly.tgproxy.ui.theme.LocalProtocolColors
import com.mirrly.tgproxy.ui.theme.TextMuted
import com.mirrly.tgproxy.ui.theme.TextWhite
import com.mirrly.tgproxy.ui.theme.fadingEdges
import com.mirrly.tgproxy.ui.theme.springPress

internal enum class EcoFilter { ALL, PC, ANDROID }

internal enum class EcoSection { PC, ANDROID, TOOLS }

internal enum class EcoActionMode { SEND_TO_PC, SHARE_LINK }

internal data class EcoProjectItem(
    val id: String,
    val title: String,
    val platformBadge: String,
    @StringRes val descRes: Int,
    @DrawableRes val iconRes: Int,
    val url: String,
    val section: EcoSection,
    val isDesktopTarget: Boolean = false,
    val isAndroidTarget: Boolean = false
) {
    val shareMode: EcoActionMode
        get() = if (isDesktopTarget && !isAndroidTarget) {
            EcoActionMode.SEND_TO_PC
        } else {
            EcoActionMode.SHARE_LINK
        }
}

private const val MIRRLY_DEV_PORTAL_URL = "https://mirrlydev.github.io/Mirrly-TG-Proxy-Web/"

internal val ECO_PROJECTS = listOf(
    EcoProjectItem(
        id = "zapret",
        title = "Zapret Mirrly GUI",
        platformBadge = "Windows",
        descRes = R.string.ecosystem_desc_zapret,
        iconRes = R.drawable.mirrly_app_zapret,
        url = "https://github.com/MirrlyDev/zapret-mirrly-gui/releases/latest",
        section = EcoSection.PC,
        isDesktopTarget = true
    ),
    EcoProjectItem(
        id = "proxy",
        title = "Mirrly Proxy",
        platformBadge = "Windows",
        descRes = R.string.ecosystem_desc_proxy,
        iconRes = R.drawable.mirrly_app_proxy,
        url = "https://github.com/MirrlyDev/Mirrly-Proxy/releases/latest",
        section = EcoSection.PC,
        isDesktopTarget = true
    ),
    EcoProjectItem(
        id = "mirrly",
        title = "Mirrly",
        platformBadge = "Windows",
        descRes = R.string.ecosystem_desc_mirrly,
        iconRes = R.drawable.mirrly_app_mirrly,
        url = "https://github.com/MirrlyDev/Mirrly/releases/latest",
        section = EcoSection.PC,
        isDesktopTarget = true
    ),
    EcoProjectItem(
        id = "mirrlygram",
        title = "MirrlyGram",
        platformBadge = "Android",
        descRes = R.string.ecosystem_desc_mirrlygram,
        iconRes = R.drawable.mirrly_app_mirrlygram,
        url = "https://github.com/MirrlyDev/MirrlyGram/releases/latest",
        section = EcoSection.ANDROID,
        isAndroidTarget = true
    ),
    EcoProjectItem(
        id = "bench",
        title = "MirrlyBench",
        platformBadge = "Android · Windows",
        descRes = R.string.ecosystem_desc_bench,
        iconRes = R.drawable.mirrly_app_bench,
        url = "https://github.com/MirrlyDev/MirrlyBench/releases/latest",
        section = EcoSection.TOOLS,
        isDesktopTarget = true,
        isAndroidTarget = true
    ),
    EcoProjectItem(
        id = "engine",
        title = "mirrlyengine",
        platformBadge = "Rust · 5 OS",
        descRes = R.string.ecosystem_desc_engine,
        iconRes = R.drawable.mirrly_app_engine,
        url = "https://github.com/MirrlyDev/mirrlyengine",
        section = EcoSection.TOOLS
    )
)

internal fun filterEcosystemProjects(filter: EcoFilter): List<EcoProjectItem> = when (filter) {
    EcoFilter.ALL -> ECO_PROJECTS
    EcoFilter.PC -> ECO_PROJECTS.filter { it.isDesktopTarget }
    EcoFilter.ANDROID -> ECO_PROJECTS.filter { it.isAndroidTarget }
}

/**
 * Compact outline-only capsule button placed on HomeScreen beside @WhyOKyHb.
 */
@Composable
fun MirrlyAppsCapsuleButton(
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .height(24.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Transparent)
            .border(1.dp, accentColor.copy(alpha = 0.62f), RoundedCornerShape(12.dp))
            .springPress(onClick = {
                HapticHelper.performTapClick(context)
                onClick()
            })
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Canvas(modifier = Modifier.size(11.dp)) {
                val cell = size.width * 0.36f
                val gap = size.width * 0.28f
                val r = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
                val sw = Stroke(width = 1.1.dp.toPx())
                drawRoundRect(accentColor, Offset(0f, 0f), Size(cell, cell), r, style = sw)
                drawRoundRect(accentColor, Offset(cell + gap, 0f), Size(cell, cell), r, style = sw)
                drawRoundRect(accentColor, Offset(0f, cell + gap), Size(cell, cell), r, style = sw)
                drawRoundRect(accentColor, Offset(cell + gap, cell + gap), Size(cell, cell), r, style = sw)
            }
            Text(
                text = stringResource(R.string.home_apps_capsule),
                color = accentColor,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Canonical Zero-Popup bottom sheet showcasing MirrlyDev PC & Android projects.
 * Renders in a ModalBottomSheet window above Scaffold.topBar with hardware backdrop blur.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MirrlyEcosystemSheet(
    onDismiss: () -> Unit,
    accentColor: Color = LocalProtocolColors.current.primary
) {
    val context = LocalContext.current
    var activeFilterName by rememberSaveable { mutableStateOf(EcoFilter.ALL.name) }
    val activeFilter = remember(activeFilterName) {
        runCatching { EcoFilter.valueOf(activeFilterName) }.getOrDefault(EcoFilter.ALL)
    }
    var pendingExternalUrl by remember { mutableStateOf<String?>(null) }

    val sendToPcChooserTitle = stringResource(R.string.ecosystem_share_chooser)
    val shareLinkChooserTitle = stringResource(R.string.ecosystem_share_link_chooser)
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val maxListHeight = (screenHeightDp * 0.64f).dp.coerceAtLeast(220.dp)

    fun shareProject(item: EcoProjectItem) {
        HapticHelper.performTapClick(context)
        val chooserTitle = when (item.shareMode) {
            EcoActionMode.SEND_TO_PC -> sendToPcChooserTitle
            EcoActionMode.SHARE_LINK -> shareLinkChooserTitle
        }
        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "${item.title} · ${item.platformBadge}: ${item.url}")
            }
            val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
        }
    }

    val filtered = remember(activeFilter) { filterEcosystemProjects(activeFilter) }

    MirrlyModalBottomSheet(
        onDismissRequest = onDismiss,
        maxTabletWidth = 480.dp,
        containerColor = AmoledBackground.copy(alpha = 0.94f),
        scrimColor = AmoledBackground.copy(alpha = 0.65f),
        borderWidth = 0.dp,
        enableBackdropBlur = true,
        blurRadiusPx = 60
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MirrlyBottomSheetHeader(
                title = stringResource(R.string.ecosystem_title),
                subtitle = stringResource(R.string.ecosystem_subtitle),
                onClose = onDismiss
            )

            // Filter pills (outline-only, dynamic theme accent)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    EcoFilter.ALL to R.string.ecosystem_filter_all,
                    EcoFilter.PC to R.string.ecosystem_filter_pc,
                    EcoFilter.ANDROID to R.string.ecosystem_filter_android
                ).forEach { (filter, labelRes) ->
                    val active = activeFilter == filter
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (active) 1.4.dp else 1.dp,
                                color = if (active) accentColor else AmoledBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .background(Color.Transparent)
                            .springPress(onClick = {
                                HapticHelper.performTapClick(context)
                                activeFilterName = filter.name
                            })
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) accentColor else TextWhite.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Scrollable grouped outline catalog
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxListHeight)
                    .fadingEdges(topFadeHeight = 14.dp, bottomFadeHeight = 20.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 2.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (activeFilter == EcoFilter.ALL) {
                    val sections = listOf(
                        EcoSection.PC to R.string.ecosystem_section_pc,
                        EcoSection.ANDROID to R.string.ecosystem_section_android,
                        EcoSection.TOOLS to R.string.ecosystem_section_tools
                    )
                    sections.forEach { (section, labelRes) ->
                        val items = filtered.filter { it.section == section }
                        if (items.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                EcoSectionLabel(stringResource(labelRes))
                                EcoGroupedSection(
                                    items = items,
                                    accentColor = accentColor,
                                    onOpen = { item ->
                                        HapticHelper.performTapClick(context)
                                        pendingExternalUrl = item.url
                                    },
                                    onShare = { item -> shareProject(item) }
                                )
                            }
                        }
                    }
                } else {
                    EcoGroupedSection(
                        items = filtered,
                        accentColor = accentColor,
                        onOpen = { item ->
                            HapticHelper.performTapClick(context)
                            pendingExternalUrl = item.url
                        },
                        onShare = { item -> shareProject(item) }
                    )
                }

                // Portal CTA (outline-only, confirmed via ExternalLinkConfirmDialog)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .background(Color.Transparent)
                        .springPress(onClick = {
                            HapticHelper.performTapClick(context)
                            pendingExternalUrl = MIRRLY_DEV_PORTAL_URL
                        })
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MirrlyIcon(
                            id = R.drawable.ic_globe,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.ecosystem_portal_btn),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }

    pendingExternalUrl?.let { targetUrl ->
        ExternalLinkConfirmDialog(
            url = targetUrl,
            onDismiss = { pendingExternalUrl = null }
        )
    }
}

@Composable
private fun EcoSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        color = TextMuted,
        letterSpacing = 0.8.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun EcoGroupedSection(
    items: List<EcoProjectItem>,
    accentColor: Color,
    onOpen: (EcoProjectItem) -> Unit,
    onShare: (EcoProjectItem) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AmoledBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, item ->
                EcoProjectRow(
                    item = item,
                    accentColor = accentColor,
                    onOpen = { onOpen(item) },
                    onShare = { onShare(item) }
                )
                if (index < items.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .height(1.dp)
                            .background(AmoledBorder.copy(alpha = 0.55f))
                    )
                }
            }
        }
    }
}

@Composable
private fun EcoProjectRow(
    item: EcoProjectItem,
    accentColor: Color,
    onOpen: () -> Unit,
    onShare: () -> Unit
) {
    val isPcOnly = item.shareMode == EcoActionMode.SEND_TO_PC
    val secondaryIcon = if (isPcOnly) R.drawable.ic_send else R.drawable.ic_export
    val secondaryLabelRes = if (isPcOnly) {
        R.string.ecosystem_action_send_pc
    } else {
        R.string.ecosystem_action_share
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpen),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Image(
                    painter = painterResource(id = item.iconRes),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, AmoledBorder.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.title,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.platformBadge,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = stringResource(item.descRes),
                fontSize = 12.sp,
                color = TextWhite.copy(alpha = 0.80f),
                lineHeight = 16.5.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, accentColor.copy(alpha = 0.68f), RoundedCornerShape(10.dp))
                    .background(Color.Transparent)
                    .springPress(onClick = onOpen)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.ecosystem_action_open),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, AmoledBorder, RoundedCornerShape(10.dp))
                    .background(Color.Transparent)
                    .springPress(onClick = onShare)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MirrlyIcon(
                        id = secondaryIcon,
                        contentDescription = null,
                        tint = TextWhite.copy(alpha = 0.82f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(secondaryLabelRes),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextWhite.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
