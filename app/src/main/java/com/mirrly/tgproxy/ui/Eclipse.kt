// SPDX-License-Identifier: GPL-3.0-or-later
package com.mirrly.tgproxy.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirrly.tgproxy.MirrlyApplication
import com.mirrly.tgproxy.R
import com.mirrly.tgproxy.ui.icon.MirrlyIcon
import com.mirrly.tgproxy.ui.theme.*
import kotlinx.coroutines.launch

private val Ruby = Color(0xFFFF3342)

@Composable
internal fun EclipseButton(state: ProxyUiState, modifier: Modifier, glow: Float, stroke: Float) {
    val reduce by MirrlyApplication.instance.prefsManager.animationsDisabledFlow.collectAsState()
    val on = state == ProxyUiState.CONNECTED
    val starting = state == ProxyUiState.CONNECTING || state == ProxyUiState.DISCONNECTING
    val pulse = if (on && !reduce) {
        val transition = rememberInfiniteTransition(label = "eclipse")
        transition.animateFloat(0.94f, 1f, infiniteRepeatable(
            animation = tween(1650), repeatMode = RepeatMode.Reverse), label = "corona").value
    } else 1f
    Box(modifier, contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.kr_eclipse), null,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = pulse
                scaleY = pulse
                alpha = if (on) 1f else if (starting) 0.64f else 0.88f
            })
        if (on) Canvas(Modifier.fillMaxSize()) {
            drawCircle(Ruby.copy(alpha = (0.18f * glow).coerceIn(0f,0.5f)),
                radius = size.minDimension * 0.34f * pulse, style = Stroke(size.minDimension * .048f))
        }
        if (starting && !reduce) CircularProgressIndicator(
            modifier = Modifier.fillMaxSize(.49f), strokeWidth = 2.dp, color = Ruby)
        Canvas(modifier = Modifier.fillMaxSize(.235f)) {
            val width = (size.minDimension * .102f * (stroke / 2f).coerceIn(.75f,1.3f))
            val c = if (starting) Ruby else Color.White
            drawArc(c, -53f, 286f, false, topLeft = Offset(width, width),
                size = androidx.compose.ui.geometry.Size(size.width-2*width,size.height-2*width),
                style = Stroke(width,cap = StrokeCap.Round))
            drawLine(c,Offset(center.x,width*.55f),Offset(center.x,center.y),width, StrokeCap.Round)
        }
    }
}

@Composable
internal fun EclipseHeader(items: List<Pair<Int, () -> Unit>>, hasUpdate: Boolean) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("KR4V3R", fontStyle = FontStyle.Italic, fontWeight = FontWeight.Black,
                fontSize = 25.sp, lineHeight = 27.sp, color = TextWhite)
            Text("TG PROXY", letterSpacing = 3.5.sp, fontSize = 11.sp,
                fontWeight = FontWeight.Bold, color = Ruby, lineHeight = 16.sp)
        }
        Box {
            val menuTitle = stringResource(R.string.kr_menu)
            IconButton(onClick = { open = true }, modifier = Modifier.semantics { contentDescription = menuTitle }) {
                Canvas(Modifier.size(25.dp)) {
                    listOf(.32f,.72f,.42f).forEachIndexed { index, x ->
                        val y = size.height * (.19f + .31f * index)
                        drawLine(Color.White, Offset(0f,y),Offset(size.width,y),1.6.dp.toPx(),StrokeCap.Round)
                        drawCircle(Color.Black,3.dp.toPx(),Offset(size.width*x,y))
                        drawCircle(Color.White,2.4.dp.toPx(),Offset(size.width*x,y),style=Stroke(1.5.dp.toPx()))
                    }
                }
            }
            if (hasUpdate) Box(Modifier.align(Alignment.TopEnd).size(7.dp).background(Ruby,CircleShape))
            DropdownMenu(expanded = open,onDismissRequest = { open = false }) {
                items.forEach { (id,callback) ->
                    DropdownMenuItem(text = { Text(stringResource(id)) }, onClick = { open = false; callback() })
                }
            }
        }
    }
}

@Composable
internal fun EclipseNavigation(onLogs: () -> Unit, onSettings: () -> Unit, onHome: () -> Unit, settings: Boolean = false) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
        HorizontalDivider(color = AmoledBorder)
        Row(Modifier.fillMaxWidth()) {
            listOf(R.string.kr_home,R.string.kr_log,R.string.action_settings).forEachIndexed { i,id ->
                val color = if (i == (if(settings) 2 else 0)) Ruby else TextWhite
                Column(Modifier.weight(1f).clickable(onClick = listOf(onHome,onLogs,onSettings)[i])
                    .padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    MirrlyIcon(id=listOf(R.drawable.kr_home,R.drawable.ic_history,R.drawable.ic_settings)[i],
                        contentDescription=null,modifier=Modifier.size(21.dp), tint=color)
                    Text(stringResource(id),color=color,fontSize=11.sp,maxLines=1)
                }
            }
        }
    }
}

@Composable
private fun HubGroup(label: Int, entries: List<Triple<Int, Int, () -> Unit>>) {
    val prefs = MirrlyApplication.instance.prefsManager
    val auto by prefs.autoPilotModeFlow.collectAsState()
    Text(stringResource(label),color=TextWhite,fontSize=17.sp,fontWeight=FontWeight.Bold,
        modifier=Modifier.padding(top=16.dp,bottom=8.dp))
    Surface(shape=RoundedCornerShape(14.dp),color=AmoledSurfaceLow,border=BorderStroke(1.dp,AmoledBorder)) {
        Column {
            entries.forEachIndexed { i,(icon,title,action) ->
                if(i>0) HorizontalDivider(Modifier.padding(horizontal=12.dp),color=AmoledBorder)
                Row(Modifier.fillMaxWidth().clickable(onClick=action).heightIn(min=51.dp)
                    .padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically) {
                    MirrlyIcon(id=icon,contentDescription=null,tint=Ruby,modifier=Modifier.size(21.dp))
                    Text(stringResource(title),Modifier.weight(1f).padding(horizontal=11.dp),color=TextWhite,fontSize=15.sp)
                    if(title == R.string.settings_category_autopilot && auto != 2) {
                        Switch(checked = auto == 1, onCheckedChange = { prefs.setAutoPilotEnabled(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor=Color.White,checkedTrackColor=Color(0xFFD80B1A)))
                    } else {
                        MirrlyIcon(id=R.drawable.ic_chevron_right,contentDescription=null,tint=TextMuted,modifier=Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun EclipseSettings(onBack: () -> Unit,onLogs: () -> Unit,onNetwork: () -> Unit,
    onVpn: () -> Unit,onCategory: (SettingsCategory) -> Unit,onDiagnostic: () -> Unit,
    onUpdate: () -> Unit,onLanguage: (String) -> Unit) {
    var languages by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().statusBarsPadding(),horizontalAlignment=Alignment.CenterHorizontally) {
        Column(Modifier.weight(1f).adaptiveContainerWidth(600.dp).verticalScroll(scroll).padding(17.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                Text(stringResource(R.string.action_settings), Modifier.weight(1f),color=TextWhite,
                    fontWeight=FontWeight.Black,fontSize=28.sp)
                Image(painterResource(R.drawable.kr_eclipse),null,Modifier.size(54.dp))
            }
            HubGroup(R.string.kr_connection,listOf(
                Triple(R.drawable.ic_dalink_chain,R.string.settings_category_network,onNetwork),
                Triple(R.drawable.ic_shield,R.string.kr_vpn,onVpn),
                Triple(R.drawable.ic_auto_select,R.string.settings_category_autopilot,{onCategory(SettingsCategory.AUTOPILOT)})
            ))
            HubGroup(R.string.kr_app,listOf(
                Triple(R.drawable.ic_speed_balanced,R.string.kr_appearance,{onCategory(SettingsCategory.APPEARANCE)}),
                Triple(R.drawable.ic_settings,R.string.settings_category_system,{onCategory(SettingsCategory.SYSTEM)}),
                Triple(R.drawable.ic_globe,R.string.settings_language_title,{languages=true})
            ))
            HubGroup(R.string.kr_help,listOf(
                Triple(R.drawable.ic_traffic_pulse,R.string.kr_diagnostics,onDiagnostic),
                Triple(R.drawable.ic_refresh,R.string.content_desc_updates,onUpdate),
                Triple(R.drawable.ic_info_circle,R.string.kr_about,{onCategory(SettingsCategory.ABOUT)})
            ))
        }
        EclipseNavigation(onLogs,{scope.launch { scroll.animateScrollTo(0) }},onBack,true)
    }
    if (languages) AlertDialog(onDismissRequest={languages=false}, title={Text(stringResource(R.string.settings_language_title))},
        text={Column {
            listOf("system" to R.string.settings_language_system,"ru" to R.string.settings_language_ru,
                "en" to R.string.settings_language_en,"fa" to R.string.settings_language_fa).forEach { (tag,label) ->
                TextButton(onClick={languages=false;onLanguage(tag)},modifier=Modifier.fillMaxWidth()) {Text(stringResource(label))}
            }
        }},confirmButton={TextButton(onClick={languages=false}) {Text(stringResource(R.string.action_back))}})
}
