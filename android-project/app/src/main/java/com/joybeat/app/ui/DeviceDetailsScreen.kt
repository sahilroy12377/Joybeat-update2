package com.joybeat.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joybeat.app.AudioLogDb
import com.joybeat.app.DeviceAggregate
import com.joybeat.app.DeviceConfig
import com.joybeat.app.SessionLog
import com.joybeat.app.SignalAnalyzer
import com.joybeat.app.ui.components.AnimatedBatteryIndicator
import com.joybeat.app.ui.components.FloatingDeviceArtwork
import com.joybeat.app.ui.theme.LocalJoybeatColors
import com.joybeat.app.ui.theme.deviceAccentFor
import com.joybeat.app.ui.theme.tabular

/**
 * Dedicated zoom-in Device Details screen with continuous gentle floating hero artwork
 * and a per-device Gaming Mode switch that transforms the aesthetic into an obsidian
 * tactical theme with electric cyan, violet, and acid-mint glow (no flat gold).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceDetailsScreen(
    device: DeviceConfig,
    aggregate: DeviceAggregate?,
    activeSession: SessionLog?,
    isConnected: Boolean,
    volumePct: Int,
    batteryPct: Int?,
    gameModeEnabled: Boolean,
    onBack: () -> Unit,
    onToggleGameMode: (Boolean) -> Unit,
    onOpenSoundPanel: () -> Unit,
    isConnectedElsewhere: Boolean = false,
    onOpenOutputSwitcher: () -> Unit = {},
    accumulatedDurationMs: Long = 0L,
    liveDeltaMs: Long = 0L,
    connectedDurationMs: Long = 0L,
    totalConnectedDurationMs: Long = 0L,
    liveConnectedDeltaMs: Long = 0L,
    routeChips: List<DeviceConfig> = emptyList(),
    activeOutputId: String? = null,
    connectedIds: Set<String> = emptySet(),
    onPickOutputRoute: (String?) -> Unit = { onOpenOutputSwitcher() }
) {
    val colors = LocalJoybeatColors.current
    val isWired = device.connectionType == AudioLogDb.CONN_WIRED
    val devAccent = deviceAccentFor(device.deviceKey, colors.isDarkSurface)

    // True Gaming Mode palette: obsidian chassis + neon electric cyan / violet / acid-mint
    val neonCyan = Color(0xFF00F0FF)
    val neonViolet = Color(0xFF8B5CF6)
    val neonMint = Color(0xFF22FF88)
    val gamingBg = Color(0xFF070A12)
    val gamingCard = Color(0xFF0D121F)
    val gamingCardAlt = Color(0xFF12192B)

    val screenBg by animateColorAsState(
        targetValue = if (gameModeEnabled) gamingBg else colors.canvas,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "detailBg"
    )
    val cardBg by animateColorAsState(
        targetValue = if (gameModeEnabled) gamingCard else colors.surface,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "detailCardBg"
    )
    val subtleBg by animateColorAsState(
        targetValue = if (gameModeEnabled) gamingCardAlt else colors.surfaceAlt,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "detailSubtleBg"
    )
    val textPrimary by animateColorAsState(
        targetValue = if (gameModeEnabled) Color(0xFFF3FAFF) else colors.textPrimary,
        animationSpec = tween(300),
        label = "detailTextPrimary"
    )
    val textSecondary by animateColorAsState(
        targetValue = if (gameModeEnabled) Color(0xFF9FB6CC) else colors.textMuted,
        animationSpec = tween(300),
        label = "detailTextSecondary"
    )

    val cornerRadius = if (gameModeEnabled) 10.dp else 22.dp
    val accentPrimary = if (gameModeEnabled) neonCyan else devAccent.primary
    val accentBorder = if (gameModeEnabled) neonCyan.copy(alpha = 0.58f) else devAccent.primary.copy(alpha = 0.30f)

    // Continuous subtle floating rhythm for the hero card even after zoom-in completes.
    val heroTransition = rememberInfiniteTransition(label = "details_hero_float")
    val cardFloatY by heroTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cardFloatY"
    )
    val glowPulse by heroTransition.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )
    val scanShift by heroTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scanShift"
    )

    val lastRssi = activeSession?.lastRssiDbm ?: aggregate?.lastRssiDbm
    val signalText = if (isWired) {
        SignalAnalyzer.WIRED_LABEL
    } else {
        SignalAnalyzer.formatSignalDetailed(
            lastRssi,
            activeSession?.proximityTrend ?: aggregate?.lastProximityTrend,
            isWired = false
        )
    }

    val isAnyConnected = isConnected || isConnectedElsewhere
    val effectiveLiveDeltaMs = if (isConnected) liveDeltaMs.coerceAtLeast(0L) else 0L
    val effectiveConnDeltaMs = if (isAnyConnected) liveConnectedDeltaMs.coerceAtLeast(0L) else 0L
    val liveConnectedTimerMs = connectedDurationMs.coerceAtLeast(0L) + effectiveConnDeltaMs
    val liveSessionDurationMs = (activeSession?.durationMs ?: 0L) + effectiveLiveDeltaMs
    val totalAccumulatedMs = maxOf(
        accumulatedDurationMs,
        aggregate?.totalDurationMs ?: 0L,
        activeSession?.durationMs ?: 0L
    ) + effectiveLiveDeltaMs
    val totalConnectedAccumulatedMs = maxOf(
        totalConnectedDurationMs,
        liveConnectedTimerMs,
        totalAccumulatedMs
    )
    val effectiveBattery = if (isWired) null else (batteryPct ?: activeSession?.batteryPct ?: device.lastBatteryPct)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .clickable(enabled = false, onClick = {})
    ) {
        // Subtle ambient tactical neon glow backdrop when Game Mode is ON
        if (gameModeEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to neonCyan.copy(alpha = 0.16f * glowPulse),
                        0.55f to neonViolet.copy(alpha = 0.08f * glowPulse),
                        1.0f to Color.Transparent,
                        center = Offset(size.width * 0.5f, size.height * 0.22f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.5f, size.height * 0.22f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to neonMint.copy(alpha = 0.11f * glowPulse),
                        1.0f to Color.Transparent,
                        center = Offset(size.width * 0.85f, size.height * 0.82f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.85f, size.height * 0.82f)
                )
                // Moving subtle tactical scan line
                val scanY = size.height * scanShift
                drawLine(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.5f to neonCyan.copy(alpha = 0.14f),
                        1.0f to Color.Transparent
                    ),
                    start = Offset(0f, scanY),
                    end = Offset(size.width, scanY),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(if (gameModeEnabled) 8.dp else 12.dp))
                        .background(cardBg)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (gameModeEnabled) "TACTICAL PROFILE" else "DEVICE DETAILS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = accentPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = device.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .background(
                            if (gameModeEnabled) neonMint.copy(alpha = 0.16f) else subtleBg,
                            RoundedCornerShape(if (gameModeEnabled) 6.dp else 10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = when {
                            gameModeEnabled -> "GAME"
                            isConnected -> "OUTPUT"
                            isConnectedElsewhere -> "LINKED"
                            else -> "IDLE"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = when {
                            gameModeEnabled -> neonMint
                            isConnected -> devAccent.primary
                            isConnectedElsewhere -> textPrimary
                            else -> textSecondary
                        },
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Hero card with continuous gentle floating effect + single device artwork
                item {
                    val heroBorderBrush = if (gameModeEnabled) {
                        Brush.linearGradient(
                            colors = listOf(
                                neonCyan.copy(alpha = glowPulse),
                                neonViolet.copy(alpha = 0.72f),
                                neonMint.copy(alpha = glowPulse * 0.9f)
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(accentBorder, accentBorder)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(if (gameModeEnabled) 10.dp else 26.dp),
                        color = cardBg,
                        border = BorderStroke(if (gameModeEnabled) 1.5.dp else 1.dp, heroBorderBrush),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationY = cardFloatY.dp.toPx()
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                gameModeEnabled -> neonMint
                                                isConnected -> devAccent.primary
                                                isConnectedElsewhere -> accentPrimary.copy(alpha = 0.55f)
                                                else -> textSecondary
                                            }
                                        )
                                )
                                Text(
                                    text = when {
                                        gameModeEnabled && isConnected -> "ACTIVE OUTPUT · GAMING"
                                        gameModeEnabled && isConnectedElsewhere -> "CONNECTED · STANDBY"
                                        gameModeEnabled -> "LOW-LATENCY TAG READY"
                                        isConnected -> "Active Output"
                                        isConnectedElsewhere -> "Connected · Standby"
                                        else -> "Standby"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = if (gameModeEnabled) 0.8.sp else 0.sp
                                    ),
                                    color = if (gameModeEnabled) neonCyan else if (isConnected) devAccent.primary else textSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            FloatingDeviceArtwork(
                                device = device,
                                isActive = isConnected || isConnectedElsewhere || gameModeEnabled,
                                size = 158.dp
                            )

                            Text(
                                text = device.displayName,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = device.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(subtleBg, RoundedCornerShape(if (gameModeEnabled) 6.dp else 10.dp))
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    AnimatedBatteryIndicator(
                                        batteryPct = effectiveBattery,
                                        isWired = isWired,
                                        isActive = isConnected || isConnectedElsewhere,
                                        gameMode = gameModeEnabled
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .background(subtleBg, RoundedCornerShape(if (gameModeEnabled) 6.dp else 10.dp))
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "Volume $volumePct%",
                                        style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.SemiBold),
                                        color = if (gameModeEnabled) Color(0xFFE2F8FF) else textPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // Per-device Game Mode switch card
                item {
                    val toggleBorder = if (gameModeEnabled) {
                        BorderStroke(1.4.dp, neonViolet.copy(alpha = 0.85f))
                    } else {
                        BorderStroke(1.dp, colors.border)
                    }
                    Surface(
                        shape = RoundedCornerShape(cornerRadius),
                        color = cardBg,
                        border = toggleBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(
                                                if (gameModeEnabled) neonCyan.copy(alpha = 0.14f) else subtleBg,
                                                RoundedCornerShape(if (gameModeEnabled) 8.dp else 12.dp)
                                            )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SportsEsports,
                                            contentDescription = "Game Mode",
                                            tint = if (gameModeEnabled) neonCyan else devAccent.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Game Mode",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = textPrimary
                                        )
                                        Text(
                                            text = if (gameModeEnabled) {
                                                "GAMING ACTIVE · Sessions tagged for Game Mode logs"
                                            } else {
                                                "Tag this device for gaming sessions & sound panel"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (gameModeEnabled) neonMint else textSecondary
                                        )
                                    }
                                }

                                Switch(
                                    checked = gameModeEnabled,
                                    onCheckedChange = onToggleGameMode,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color(0xFF041016),
                                        checkedTrackColor = neonCyan,
                                        checkedBorderColor = neonMint,
                                        uncheckedThumbColor = colors.textSecondary,
                                        uncheckedTrackColor = colors.surfaceAlt,
                                        uncheckedBorderColor = colors.border
                                    )
                                )
                            }

                            if (gameModeEnabled) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TacticalTag(label = "LOW-LATENCY TAG", tint = neonCyan)
                                    TacticalTag(label = "LOGGED IN GAME TAB", tint = neonViolet)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenSoundPanel,
                                    shape = RoundedCornerShape(if (gameModeEnabled) 8.dp else 12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (gameModeEnabled) neonCyan.copy(alpha = 0.6f) else colors.border
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = "Open Sound Panel",
                                        tint = if (gameModeEnabled) neonCyan else devAccent.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = "Sound Panel",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (gameModeEnabled) neonCyan else textPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onPickOutputRoute(null) },
                                    shape = RoundedCornerShape(if (gameModeEnabled) 8.dp else 12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (gameModeEnabled) neonMint.copy(alpha = 0.6f) else colors.border
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = "Switch Output",
                                        tint = if (gameModeEnabled) neonMint else devAccent.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = "Switch Output",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (gameModeEnabled) neonMint else textPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (routeChips.isNotEmpty()) {
                                val activeGreen = if (gameModeEnabled || colors.isDarkSurface) Color(0xFF22C55E) else Color(0xFF16A34A)
                                val activeGreenSoft = if (gameModeEnabled || colors.isDarkSurface) Color(0xFF0E2A1A) else Color(0xFFDCFCE7)
                                val connectedBlue = if (gameModeEnabled || colors.isDarkSurface) Color(0xFF60A5FA) else Color(0xFF2563EB)
                                val connectedBlueSoft = if (gameModeEnabled || colors.isDarkSurface) Color(0xFF11223F) else Color(0xFFDBEAFE)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                ) {
                                    routeChips.forEach { route ->
                                        val isRouteActive = activeOutputId != null && route.instanceId == activeOutputId
                                        val isRouteConnected = !isRouteActive && connectedIds.contains(route.instanceId)
                                        val chipLabel = if (route.connectionType == AudioLogDb.CONN_WIRED) "Wired" else route.displayName
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    when {
                                                        isRouteActive -> activeGreenSoft
                                                        isRouteConnected -> connectedBlueSoft
                                                        else -> subtleBg
                                                    }
                                                )
                                                .clickable {
                                                    onPickOutputRoute(if (route.connectionType == AudioLogDb.CONN_WIRED) null else route.displayName)
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            isRouteActive -> activeGreen
                                                            isRouteConnected -> connectedBlue
                                                            else -> textSecondary.copy(alpha = 0.45f)
                                                        }
                                                    )
                                            )
                                            Text(
                                                text = chipLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isRouteActive || isRouteConnected) FontWeight.SemiBold else FontWeight.Medium
                                                ),
                                                color = when {
                                                    isRouteActive -> activeGreen
                                                    isRouteConnected -> connectedBlue
                                                    else -> textPrimary
                                                },
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isRouteActive) {
                                                Text(
                                                    text = "Active",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier
                                                        .background(activeGreen, RoundedCornerShape(5.dp))
                                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            } else if (isRouteConnected) {
                                                Text(
                                                    text = "Connected",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                    color = connectedBlue,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Telemetry Card
                item {
                    Surface(
                        shape = RoundedCornerShape(cornerRadius),
                        color = cardBg,
                        border = BorderStroke(
                            1.dp,
                            if (gameModeEnabled) neonCyan.copy(alpha = 0.28f) else colors.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = "Live telemetry",
                                    tint = accentPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (gameModeEnabled) "LIVE TELEMETRY" else "Live Telemetry",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        letterSpacing = if (gameModeEnabled) 0.8.sp else 0.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = textPrimary
                                )
                            }

                            DetailStatRow(
                                label = "Connected Timer",
                                value = if (isAnyConnected) AudioLogDb.formatDuration(liveConnectedTimerMs) else "Not connected",
                                labelColor = textSecondary,
                                valueColor = if (isAnyConnected) textPrimary else textSecondary
                            )
                            DetailStatRow(
                                label = "Active Output Timer",
                                value = when {
                                    isConnected -> AudioLogDb.formatDuration(liveSessionDurationMs)
                                    isConnectedElsewhere -> "Paused · Standby"
                                    else -> "Not connected"
                                },
                                labelColor = textSecondary,
                                valueColor = if (isConnected && gameModeEnabled) neonMint else if (isConnected) accentPrimary else textPrimary
                            )
                            DetailStatRow(
                                label = "Total Connected",
                                value = AudioLogDb.formatDuration(totalConnectedAccumulatedMs),
                                labelColor = textSecondary,
                                valueColor = textPrimary
                            )
                            DetailStatRow(
                                label = "Total Active Output",
                                value = AudioLogDb.formatDuration(totalAccumulatedMs),
                                labelColor = textSecondary,
                                valueColor = if (isConnected) accentPrimary else textPrimary
                            )
                            DetailStatRow(
                                label = "Battery",
                                value = AudioLogDb.formatBatteryLabel(effectiveBattery, isWired),
                                labelColor = textSecondary,
                                valueColor = textPrimary
                            )
                            DetailStatRow(
                                label = "Signal",
                                value = signalText,
                                labelColor = textSecondary,
                                valueColor = textPrimary
                            )
                            DetailStatRow(
                                label = "Media Volume",
                                value = "$volumePct%",
                                labelColor = textSecondary,
                                valueColor = textPrimary
                            )
                        }
                    }
                }

                // Device History Metrics Grid
                item {
                    Surface(
                        shape = RoundedCornerShape(cornerRadius),
                        color = cardBg,
                        border = BorderStroke(
                            1.dp,
                            if (gameModeEnabled) neonViolet.copy(alpha = 0.32f) else colors.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (gameModeEnabled) "SESSION METRICS" else "Session Metrics",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    letterSpacing = if (gameModeEnabled) 0.8.sp else 0.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = textPrimary
                            )
                            DetailStatRow(
                                label = "Connects",
                                value = (aggregate?.connectCount ?: 0).toString(),
                                labelColor = textSecondary,
                                valueColor = textPrimary
                            )
                            DetailStatRow(
                                label = "Drops",
                                value = (aggregate?.dropCount ?: 0).toString(),
                                labelColor = textSecondary,
                                valueColor = textPrimary
                            )
                            DetailStatRow(
                                label = "Sessions",
                                value = (aggregate?.sessionCount ?: 0).toString(),
                                labelColor = textSecondary,
                                valueColor = textPrimary
                            )
                            DetailStatRow(
                                label = "First Session",
                                value = AudioLogDb.formatDuration(aggregate?.firstSessionDurationMs ?: 0L),
                                labelColor = textSecondary,
                                valueColor = textPrimary
                            )
                            DetailStatRow(
                                label = "Last 24h",
                                value = AudioLogDb.formatDuration(aggregate?.last24hDurationMs ?: 0L),
                                labelColor = textSecondary,
                                valueColor = textPrimary
                            )
                            DetailStatRow(
                                label = "Total (48h log)",
                                value = AudioLogDb.formatDuration(aggregate?.totalDurationMs ?: 0L),
                                labelColor = textSecondary,
                                valueColor = accentPrimary
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = onBack,
                        shape = RoundedCornerShape(if (gameModeEnabled) 8.dp else 14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentPrimary,
                            contentColor = if (gameModeEnabled) Color(0xFF041016) else devAccent.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = if (gameModeEnabled) "DONE" else "Done",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (gameModeEnabled) 1.sp else 0.sp
                            )
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun TacticalTag(
    label: String,
    tint: Color
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        ),
        color = tint,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .background(tint.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun DetailStatRow(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = labelColor
        )
        Spacer(modifier = Modifier.size(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.tabular().copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
