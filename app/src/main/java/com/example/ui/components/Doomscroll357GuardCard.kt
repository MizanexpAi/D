package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.SoundEngine
import com.example.service.CoraminFocusAccessibilityService
import com.example.service.Doomscroll357Config
import com.example.service.Doomscroll357Engine
import com.example.service.Doomscroll357Phase
import com.example.service.InstalledAppItem
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore

@Composable
fun Doomscroll357GuardCard(
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false
) {
    val context = LocalContext.current
    val snapshot by Doomscroll357Engine.state.collectAsStateWithLifecycle()
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showAppPicker by remember { mutableStateOf(false) }
    var isExpanded by remember { mutableStateOf(initiallyExpanded) }

    LaunchedEffect(Unit) {
        Doomscroll357Engine.loadSnapshot(context)
        while (true) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
            Doomscroll357Engine.loadSnapshot(context, nowMs)
        }
    }

    val cfg = snapshot.config
    val isLocked = snapshot.isInCooldown(nowMs)
    val coolSecLeft = snapshot.remainingCooldownSeconds(nowMs)
    val allowSecLeft = snapshot.remainingAllowanceSeconds()

    val statusAccent = when {
        !cfg.enabled -> SteelSlate
        isLocked -> LockdownRed
        snapshot.usedAllowanceSeconds > 0 -> WarningAmber
        else -> FreeGreen
    }
    val statusBadge = when {
        !cfg.enabled -> "OFF"
        isLocked -> Doomscroll357Engine.formatMinSec(coolSecLeft)
        snapshot.usedAllowanceSeconds > 0 -> Doomscroll357Engine.formatMinSec(allowSecLeft)
        else -> "${cfg.allowanceMinutes}m / ${cfg.cooldownMinutes}m"
    }

    Surface(
        color = BunkerSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("doomscroll_357_guard_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, statusAccent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header (Tap to Expand / Collapse)
            ProfessionalSectionHeader(
                title = "3/57 Guard",
                infoText = "Outside Study Hours, gives ${cfg.allowanceMinutes}m scroll time on Social/Chat apps & YouTube Shorts, then auto-locks for ${cfg.cooldownMinutes}m. Normal YouTube Classes stay free.",
                leadingIcon = Icons.Default.Shield,
                accentColor = statusAccent,
                badgeText = statusBadge,
                badgeColor = statusAccent,
                onHeaderClick = { isExpanded = !isExpanded },
                trailingContent = {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = statusAccent,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { isExpanded = !isExpanded }
                    )
                }
            )

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Live Status Meter
            if (cfg.enabled) {
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, statusAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = when {
                                        isLocked -> Icons.Default.Lock
                                        snapshot.usedAllowanceSeconds > 0 -> Icons.Default.Timer
                                        else -> Icons.Default.Shield
                                    },
                                    contentDescription = null,
                                    tint = statusAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = when {
                                        isLocked -> "Locked"
                                        snapshot.usedAllowanceSeconds > 0 -> "Counting"
                                        else -> "Ready"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = if (isLocked) {
                                    Doomscroll357Engine.formatMinSec(coolSecLeft)
                                } else {
                                    Doomscroll357Engine.formatMinSec(allowSecLeft)
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                color = statusAccent,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                softWrap = false
                            )
                        }

                        val progress = if (isLocked) {
                            (coolSecLeft.toFloat() / (cfg.cooldownMinutes * 60).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        } else {
                            (allowSecLeft.toFloat() / cfg.allowanceSeconds.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = statusAccent,
                            trackColor = ElevatedBunker
                        )
                    }
                }
            }

            // 1. Master Enable Toggle
            GuardToggleRow(
                title = "3/57 Guard",
                tagText = if (cfg.enabled) "ON" else "OFF",
                icon = Icons.Default.Shield,
                checked = cfg.enabled,
                accent = FreeGreen,
                tag = "switch_doomscroll_357_enabled"
            ) { wantOn ->
                SoundEngine.playAnimeTap()
                Doomscroll357Engine.updateConfig(context) { it.copy(enabled = wantOn) }
                if (wantOn) {
                    com.example.service.LockdownForegroundService.startService(context)
                }
                CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
            }

            if (cfg.enabled) {
                // 2. Home Presence Guard (Wi-Fi + Anti-Bypass Mobile Data at Home, Free Outside) vs 24/7 Everywhere
                GuardToggleRow(
                    title = if (cfg.wifiOnly) "Home Guard (Free Outside)" else "24/7 Everywhere (Home + Outside)",
                    tagText = if (cfg.wifiOnly) "At Home" else "24/7",
                    icon = if (cfg.wifiOnly) Icons.Default.Wifi else Icons.Default.Public,
                    checked = cfg.wifiOnly,
                    accent = FreeCyan,
                    tag = "switch_doomscroll_357_wifi_only"
                ) { wifiOnly ->
                    SoundEngine.playAnimeTap()
                    Doomscroll357Engine.updateConfig(context) { it.copy(wifiOnly = wifiOnly) }
                    CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
                }

                // 3. YouTube Smart Class Mode
                GuardToggleRow(
                    title = "YouTube Class",
                    tagText = if (cfg.youtubeSmartClassMode) "Shorts Only" else "Full App",
                    icon = Icons.Default.PlayCircle,
                    checked = cfg.youtubeSmartClassMode,
                    accent = FreeCyan,
                    tag = "switch_doomscroll_yt_smart_class"
                ) { smart ->
                    SoundEngine.playAnimeTap()
                    Doomscroll357Engine.updateConfig(context) { it.copy(youtubeSmartClassMode = smart) }
                }

                // 4. Allowance & Cooldown Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = "Allow",
                            tint = FreeCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Allow",
                            style = MaterialTheme.typography.labelSmall,
                            color = FreeCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(2, 3, 5, 10).forEach { mins ->
                            PresetChipPill(
                                text = "${mins}m",
                                selected = cfg.allowanceMinutes == mins,
                                accent = FreeCyan
                            ) {
                                SoundEngine.playAnimeTap()
                                Doomscroll357Engine.updateConfig(context) { it.copy(allowanceMinutes = mins) }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Lock",
                            tint = WarningAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Lock",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarningAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(30, 45, 57, 60).forEach { mins ->
                            PresetChipPill(
                                text = "${mins}m",
                                selected = cfg.cooldownMinutes == mins,
                                accent = WarningAmber
                            ) {
                                SoundEngine.playAnimeTap()
                                Doomscroll357Engine.updateConfig(context) { it.copy(cooldownMinutes = mins) }
                            }
                        }
                    }
                }

                // 5. Monitored Social / Chat Apps Picker Button
                Button(
                    onClick = {
                        SoundEngine.playAnimeTap()
                        showAppPicker = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElevatedBunker,
                        contentColor = TerminalWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FreeCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .testTag("btn_customize_357_apps")
                ) {
                    Icon(
                        imageVector = Icons.Default.Apps,
                        contentDescription = "Apps",
                        tint = FreeCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Apps (${cfg.monitoredPackages.size})",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }
                }
            }
        }
    }

    if (showAppPicker) {
        DoomscrollAppPickerDialog(
            selectedPackages = cfg.monitoredPackages,
            youtubeSmartClassMode = cfg.youtubeSmartClassMode,
            onToggleApp = { pkg, checked ->
                Doomscroll357Engine.toggleMonitoredPackage(context, pkg, checked)
            },
            onDismiss = { showAppPicker = false }
        )
    }
}

@Composable
private fun GuardToggleRow(
    title: String,
    tagText: String,
    icon: ImageVector,
    checked: Boolean,
    accent: Color,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = ElevatedBunker.copy(alpha = 0.6f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = TerminalWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = tagText,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = accent
                ),
                modifier = Modifier.testTag(tag)
            )
        }
    }
}

@Composable
private fun PresetChipPill(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.22f) else ElevatedBunker,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(
                width = if (selected) 1.3.dp else 1.dp,
                color = if (selected) accent else BorderHairline,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFontFamily,
            color = if (selected) accent else SteelSlate,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            softWrap = false,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun DoomscrollAppPickerDialog(
    selectedPackages: Set<String>,
    youtubeSmartClassMode: Boolean,
    onToggleApp: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        isLoading = true
        apps = withContext(Dispatchers.IO) {
            CoraminFocusAccessibilityService.loadInstalledUserApps(context)
        }
        isLoading = false
    }

    val filtered = remember(apps, query, selectedPackages) {
        val q = query.trim().lowercase()
        apps.filter { app ->
            q.isEmpty() || app.appName.lowercase().contains(q) || app.packageName.lowercase().contains(q)
        }.sortedWith(
            compareByDescending<InstalledAppItem> { it.packageName in selectedPackages }
                .thenBy { it.appName.lowercase() }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = BunkerSurface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 620.dp)
                .border(1.3.dp, FreeCyan.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                .testTag("dialog_doomscroll_357_apps")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = null,
                            tint = FreeCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "3/57 Apps",
                            style = MaterialTheme.typography.titleSmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = SteelSlate)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FreeCyan) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = FreeCyan)
                    }
                } else {
                    val greyscaleFilter = remember {
                        androidx.compose.ui.graphics.ColorFilter.colorMatrix(
                            androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) }
                        )
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered.chunked(5)) { rowApps ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowApps.forEach { app ->
                                    val isChecked = app.packageName in selectedPackages
                                    val isYtAndSmart = youtubeSmartClassMode && app.packageName in Doomscroll357Config.YOUTUBE_PACKAGES
                                    val active = isChecked || isYtAndSmart
                                    val tileColor = if (isYtAndSmart) FreeGreen else FreeCyan

                                    Surface(
                                        color = if (active) tileColor.copy(alpha = 0.16f) else ObsidianBlack.copy(alpha = 0.75f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(56.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(
                                                width = if (active) 1.4.dp else 1.dp,
                                                color = if (active) tileColor else BorderHairline,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                if (!isYtAndSmart) {
                                                    SoundEngine.playAnimeTap()
                                                    onToggleApp(app.packageName, !isChecked)
                                                }
                                            }
                                    ) {
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            if (app.iconBitmap != null) {
                                                Image(
                                                    bitmap = app.iconBitmap.asImageBitmap(),
                                                    contentDescription = app.appName,
                                                    colorFilter = if (!active) greyscaleFilter else null,
                                                    alpha = if (active) 1f else 0.55f,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .align(Alignment.Center)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.Apps,
                                                    contentDescription = app.appName,
                                                    tint = if (active) tileColor else SteelSlate,
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .align(Alignment.Center)
                                                )
                                            }

                                            if (active) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(3.dp)
                                                        .size(14.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(tileColor),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Shield,
                                                        contentDescription = null,
                                                        tint = ObsidianBlack,
                                                        modifier = Modifier.size(9.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                repeat(5 - rowApps.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = FreeGreen, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Done", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
