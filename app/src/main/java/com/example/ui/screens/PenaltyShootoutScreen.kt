package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.KickOutcome
import com.example.game.PenaltyPhase
import com.example.game.PenaltyState
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.GoldTrophy
import com.example.ui.theme.MutedMint
import com.example.ui.theme.OnElectricLime
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.StadiumSurfaceElevated
import com.example.ui.theme.TurfDark
import com.example.ui.theme.TurfLight

@Composable
fun PenaltyShootoutScreen(
    penaltyState: PenaltyState,
    onStepFrame: (Float) -> Unit,
    onAim: (Float, Float) -> Unit,
    onStrike: (Float) -> Unit,
    onKeeperDive: (Float) -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    onStepFrame(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    BackHandler(onBack = onExit)

    var powerSlider by remember { mutableFloatStateOf(0.75f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StadiumNight)
    ) {
        // Header & Kick Tracker
        Surface(color = StadiumSurface, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier.testTag("penalty_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = ChalkWhite
                        )
                    }

                    Text(
                        text = "${penaltyState.homeTeam.shortCode}  ${penaltyState.homeScore}  -  ${penaltyState.awayScore}  ${penaltyState.awayTeam.shortCode}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChalkWhite
                    )

                    Spacer(modifier = Modifier.size(48.dp))
                }

                // 5-Kick Dot Tracker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    KickDotRow(
                        label = penaltyState.homeTeam.shortCode,
                        kicks = penaltyState.homeKicks,
                        accent = penaltyState.homeTeam.primaryColor
                    )
                    KickDotRow(
                        label = penaltyState.awayTeam.shortCode,
                        kicks = penaltyState.awayKicks,
                        accent = penaltyState.awayTeam.primaryColor
                    )
                }
            }
        }

        // Interactive 3D-Perspective Goal Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(penaltyState.phase) {
                        detectTapGestures { tapOffset ->
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            val goalLeft = w * 0.12f
                            val goalRight = w * 0.88f
                            val goalTop = h * 0.22f
                            val goalBottom = h * 0.56f
                            val normX = (((tapOffset.x - goalLeft) / (goalRight - goalLeft)) * 2f - 1f)
                                .coerceIn(-0.96f, 0.96f)
                            val normY = (1f - (tapOffset.y - goalTop) / (goalBottom - goalTop))
                                .coerceIn(0.08f, 0.95f)

                            when (penaltyState.phase) {
                                PenaltyPhase.PLAYER_AIM -> onAim(normX, normY)
                                PenaltyPhase.KEEPER_READY -> onKeeperDive(normX)
                                else -> Unit
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                // Night sky & floodlight glow
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(StadiumNight, Color(0xFF10281E), TurfDark)
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, h * 0.56f)
                )
                // Turf pitch perspective
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(TurfLight, TurfDark)
                    ),
                    topLeft = Offset(0f, h * 0.56f),
                    size = Size(w, h * 0.44f)
                )

                val goalLeft = w * 0.12f
                val goalRight = w * 0.88f
                val goalW = goalRight - goalLeft
                val goalTop = h * 0.22f
                val goalBottom = h * 0.56f
                val goalH = goalBottom - goalTop

                // Penalty box line & spot
                drawLine(ChalkWhite.copy(alpha = 0.7f), Offset(0f, goalBottom), Offset(w, goalBottom), 2.dp.toPx())
                val spotCenter = Offset(w / 2f, h * 0.84f)
                drawCircle(ChalkWhite, radius = 5.dp.toPx(), center = spotCenter)

                // Goal Net Grid
                drawRect(
                    color = Color.Black.copy(alpha = 0.35f),
                    topLeft = Offset(goalLeft, goalTop),
                    size = Size(goalW, goalH)
                )
                val cols = 12
                for (i in 1 until cols) {
                    val nx = goalLeft + (goalW / cols) * i
                    drawLine(ChalkWhite.copy(alpha = 0.25f), Offset(nx, goalTop), Offset(nx, goalBottom), 1.dp.toPx())
                }
                val rows = 6
                for (j in 1 until rows) {
                    val ny = goalTop + (goalH / rows) * j
                    drawLine(ChalkWhite.copy(alpha = 0.25f), Offset(goalLeft, ny), Offset(goalRight, ny), 1.dp.toPx())
                }

                // Goal Frame
                drawRect(
                    color = ChalkWhite,
                    topLeft = Offset(goalLeft, goalTop),
                    size = Size(goalW, goalH),
                    style = Stroke(width = 5.dp.toPx())
                )

                // Goalkeeper
                val activeGkColor = if (penaltyState.phase == PenaltyPhase.KEEPER_READY || penaltyState.phase == PenaltyPhase.AI_SHOT_IN_FLIGHT) {
                    penaltyState.homeTeam.gkColor
                } else {
                    penaltyState.awayTeam.gkColor
                }
                val gkScreenX = w / 2f + penaltyState.keeperX * (goalW * 0.44f)
                val gkScreenY = goalBottom - goalH * 0.34f
                val gkW = 34.dp.toPx()
                val gkH = 54.dp.toPx()

                // Keeper shadow
                drawOval(
                    color = Color.Black.copy(alpha = 0.35f),
                    topLeft = Offset(gkScreenX - gkW * 0.7f, goalBottom - 8.dp.toPx()),
                    size = Size(gkW * 1.4f, 12.dp.toPx())
                )
                // Keeper torso & outstretched gloves
                drawRoundRect(
                    color = activeGkColor,
                    topLeft = Offset(gkScreenX - gkW / 2f, gkScreenY - gkH / 2f),
                    size = Size(gkW, gkH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx())
                )
                drawCircle(ChalkWhite, radius = 11.dp.toPx(), center = Offset(gkScreenX, gkScreenY - gkH * 0.68f))
                drawCircle(ChalkWhite, radius = 8.dp.toPx(), center = Offset(gkScreenX - gkW * 0.8f, gkScreenY - 6.dp.toPx()))
                drawCircle(ChalkWhite, radius = 8.dp.toPx(), center = Offset(gkScreenX + gkW * 0.8f, gkScreenY - 6.dp.toPx()))

                // Aim Reticle (when aiming)
                if (penaltyState.phase == PenaltyPhase.PLAYER_AIM) {
                    val tx = w / 2f + penaltyState.aimX * (goalW / 2f)
                    val ty = goalBottom - penaltyState.aimY * goalH
                    drawCircle(
                        color = ElectricLime.copy(alpha = 0.25f),
                        radius = 22.dp.toPx(),
                        center = Offset(tx, ty)
                    )
                    drawCircle(
                        color = ElectricLime,
                        radius = 18.dp.toPx(),
                        center = Offset(tx, ty),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        color = ElectricLime,
                        radius = 4.dp.toPx(),
                        center = Offset(tx, ty)
                    )
                }

                // Ball (interpolating from penalty spot to target in goal)
                val p = penaltyState.ballProgress
                val targetScreenX = w / 2f + penaltyState.aimX * (goalW / 2f)
                val targetScreenY = goalBottom - penaltyState.aimY * goalH
                val bx = spotCenter.x + (targetScreenX - spotCenter.x) * p
                val by = spotCenter.y + (targetScreenY - spotCenter.y) * p
                val ballR = (18.dp.toPx() * (1f - p * 0.42f))

                drawOval(
                    color = Color.Black.copy(alpha = 0.38f),
                    topLeft = Offset(bx - ballR, by + ballR * 0.6f),
                    size = Size(ballR * 2f, ballR * 0.8f)
                )
                drawCircle(color = ChalkWhite, radius = ballR, center = Offset(bx, by))
                drawCircle(color = Color(0xFF141B18), radius = ballR * 0.34f, center = Offset(bx, by))
            }

            // Status Banner
            if (penaltyState.statusBanner.isNotEmpty()) {
                Surface(
                    color = StadiumNight.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = penaltyState.statusBanner,
                            style = MaterialTheme.typography.titleLarge,
                            color = ElectricLime,
                            textAlign = TextAlign.Center
                        )
                        if (penaltyState.statusSubtext.isNotEmpty()) {
                            Text(
                                text = penaltyState.statusSubtext,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChalkWhite,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls
        Surface(
            color = StadiumSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (penaltyState.phase) {
                    PenaltyPhase.PLAYER_AIM -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onAim(-0.78f, 0.72f) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("TOP L", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = { onAim(0f, 0.52f) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("CENTER", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = { onAim(0.78f, 0.72f) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("TOP R", style = MaterialTheme.typography.labelSmall) }
                        }

                        Button(
                            onClick = { onStrike(powerSlider) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("penalty_strike_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricLime, contentColor = OnElectricLime)
                        ) {
                            Icon(Icons.Rounded.SportsSoccer, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("STRIKE PENALTY", style = MaterialTheme.typography.titleLarge)
                        }
                    }

                    PenaltyPhase.KEEPER_READY -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onKeeperDive(-0.75f) },
                                modifier = Modifier.weight(1f).height(54.dp).testTag("dive_left_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = SkyCyan, contentColor = StadiumNight)
                            ) { Text("DIVE LEFT", style = MaterialTheme.typography.labelLarge) }

                            Button(
                                onClick = { onKeeperDive(0f) },
                                modifier = Modifier.weight(1f).height(54.dp).testTag("dive_center_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = StadiumSurfaceElevated, contentColor = ChalkWhite)
                            ) { Text("HOLD", style = MaterialTheme.typography.labelLarge) }

                            Button(
                                onClick = { onKeeperDive(0.75f) },
                                modifier = Modifier.weight(1f).height(54.dp).testTag("dive_right_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = SkyCyan, contentColor = StadiumNight)
                            ) { Text("DIVE RIGHT", style = MaterialTheme.typography.labelLarge) }
                        }
                    }

                    PenaltyPhase.SHOOTOUT_OVER -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = onRestart,
                                modifier = Modifier.weight(1f).height(52.dp).testTag("penalty_play_again"),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime, contentColor = OnElectricLime)
                            ) { Text(stringResource(R.string.action_play_again), style = MaterialTheme.typography.labelLarge) }

                            OutlinedButton(
                                onClick = onExit,
                                modifier = Modifier.weight(1f).height(52.dp).testTag("penalty_lobby")
                            ) { Text("LOBBY", style = MaterialTheme.typography.labelLarge) }
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "WATCH THE SHOT...",
                                style = MaterialTheme.typography.labelLarge,
                                color = MutedMint
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KickDotRow(
    label: String,
    kicks: List<KickOutcome>,
    accent: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = accent)
        val count = maxOf(5, kicks.size)
        for (i in 0 until count) {
            val outcome = kicks.getOrNull(i) ?: KickOutcome.PENDING
            val dotColor = when (outcome) {
                KickOutcome.GOAL -> ElectricLime
                KickOutcome.SAVED, KickOutcome.MISSED -> CoralCrimson
                KickOutcome.PENDING -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(
                        1.5.dp,
                        if (outcome == KickOutcome.PENDING) MutedMint.copy(alpha = 0.5f) else dotColor,
                        CircleShape
                    )
            )
        }
    }
}
