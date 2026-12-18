package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CareerStats
import com.example.model.MatchPhase
import com.example.model.MatchState
import com.example.model.TeamSide
import com.example.ui.components.MatchControlDeck
import com.example.ui.components.PitchCanvas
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
import kotlin.math.ceil

@Composable
fun MatchScreen(
    matchState: MatchState,
    careerStats: CareerStats,
    onStepFrame: (Float) -> Unit,
    onMoveInput: (Float, Float) -> Unit,
    onPassPressed: () -> Unit,
    onShootHoldChanged: (Boolean) -> Unit,
    onTacklePressed: () -> Unit,
    onSwitchPressed: () -> Unit,
    onTogglePause: () -> Unit,
    onRestartMatch: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onExitToLobby: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 60fps real-time match loop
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

    BackHandler {
        if (matchState.phase == MatchPhase.FULL_TIME) {
            onExitToLobby()
        } else {
            onTogglePause()
        }
    }

    val controlledPlayer = matchState.players.firstOrNull { it.id == matchState.controlledPlayerId }
    val teamHasBall = controlledPlayer != null && matchState.ball.ownerId == controlledPlayer.id

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StadiumNight)
    ) {
        // Broadcast Scoreboard Top Bar
        ScoreboardHeader(
            matchState = matchState,
            onPauseClick = onTogglePause
        )

        // Interactive Pitch + Match Event Banners
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            PitchCanvas(
                matchState = matchState,
                modifier = Modifier.fillMaxSize()
            )

            // Match Banner (KICK OFF / GOAL! / GOLDEN GOAL)
            androidx.compose.animation.AnimatedVisibility(
                visible = matchState.bannerTitle.isNotEmpty() && matchState.phase != MatchPhase.FULL_TIME,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    color = StadiumNight.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(20.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        2.dp,
                        if (matchState.phase == MatchPhase.GOAL_CELEBRATION) ElectricLime else GoldTrophy
                    ),
                    tonalElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = matchState.bannerTitle,
                            style = MaterialTheme.typography.displayMedium,
                            color = if (matchState.phase == MatchPhase.GOAL_CELEBRATION) ElectricLime else ChalkWhite,
                            textAlign = TextAlign.Center
                        )
                        if (matchState.bannerSubtitle.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = matchState.bannerSubtitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = SkyCyan,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Pause Modal Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = matchState.isPaused && matchState.phase != MatchPhase.FULL_TIME,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                PauseOverlay(
                    careerStats = careerStats,
                    onResume = onTogglePause,
                    onRestart = onRestartMatch,
                    onToggleSound = onToggleSound,
                    onToggleHaptics = onToggleHaptics,
                    onQuit = onExitToLobby
                )
            }

            // Full Time Match Summary Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = matchState.phase == MatchPhase.FULL_TIME,
                enter = scaleIn() + fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                FullTimeOverlay(
                    matchState = matchState,
                    onPlayAgain = onRestartMatch,
                    onLobby = onExitToLobby
                )
            }
        }

        // Ergonomic Dual-Thumb Match Controls (always clear of bottom system insets)
        MatchControlDeck(
            teamHasBall = teamHasBall,
            shotCharge = matchState.shotCharge,
            onMoveInput = onMoveInput,
            onPassPressed = onPassPressed,
            onShootHoldChanged = onShootHoldChanged,
            onTacklePressed = onTacklePressed,
            onSwitchPressed = onSwitchPressed,
            modifier = Modifier.navigationBarsPadding()
        )
    }
}

@Composable
private fun ScoreboardHeader(
    matchState: MatchState,
    onPauseClick: () -> Unit
) {
    val totalSec = ceil(matchState.timeRemaining.toDouble()).toInt().coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    val clockText = if (matchState.isGoldenGoal) "GOLDEN" else "%d:%02d".format(mins, secs)

    Surface(
        color = StadiumSurface,
        modifier = Modifier.fillMaxWidth(),
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left spacer equalizing pause button
            Spacer(modifier = Modifier.size(48.dp))

            // Scoreboard Pill
            Surface(
                color = StadiumSurfaceElevated,
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = matchState.homeTeam.shortCode,
                        style = MaterialTheme.typography.labelLarge,
                        color = matchState.homeTeam.primaryColor
                    )
                    Text(
                        text = matchState.homeScore.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChalkWhite
                    )
                    Surface(
                        color = if (matchState.isGoldenGoal) GoldTrophy.copy(alpha = 0.22f) else StadiumNight,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = clockText,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (matchState.isGoldenGoal) GoldTrophy else ElectricLime,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = matchState.awayScore.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChalkWhite
                    )
                    Text(
                        text = matchState.awayTeam.shortCode,
                        style = MaterialTheme.typography.labelLarge,
                        color = matchState.awayTeam.primaryColor
                    )
                }
            }

            IconButton(
                onClick = onPauseClick,
                modifier = Modifier.testTag("pause_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = stringResource(R.string.cd_pause_match),
                    tint = ChalkWhite
                )
            }
        }
    }
}

@Composable
private fun PauseOverlay(
    careerStats: CareerStats,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onQuit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumNight.copy(alpha = 0.78f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = StadiumSurface),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "MATCH PAUSED",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ChalkWhite
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconButton(onClick = onToggleSound) {
                        Icon(
                            imageVector = if (careerStats.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            tint = if (careerStats.soundEnabled) ElectricLime else MutedMint
                        )
                    }
                    IconButton(onClick = onToggleHaptics) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = stringResource(R.string.cd_haptics_toggle),
                            tint = if (careerStats.hapticsEnabled) SkyCyan else MutedMint
                        )
                    }
                }

                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricLime, contentColor = OnElectricLime)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restart_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SkyCyan)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_restart), style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onQuit,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("quit_lobby_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralCrimson)
                ) {
                    Text(stringResource(R.string.action_quit_lobby), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun FullTimeOverlay(
    matchState: MatchState,
    onPlayAgain: () -> Unit,
    onLobby: () -> Unit
) {
    val homeWon = matchState.homeScore > matchState.awayScore
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumNight.copy(alpha = 0.85f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = StadiumSurface),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (homeWon) "VICTORY!" else "FULL TIME",
                    style = MaterialTheme.typography.headlineLarge,
                    color = if (homeWon) ElectricLime else CoralCrimson
                )
                Text(
                    text = "${matchState.homeTeam.shortCode}  ${matchState.homeScore}  -  ${matchState.awayScore}  ${matchState.awayTeam.shortCode}",
                    style = MaterialTheme.typography.displayMedium,
                    color = ChalkWhite
                )

                val stats = matchState.stats
                val homePoss = stats.homePossessionPct
                StatCompareRow("POSSESSION", "$homePoss%", "${100 - homePoss}%", homePoss / 100f)
                StatCompareRow("SHOTS", "${stats.homeShots}", "${stats.awayShots}",
                    ratio(stats.homeShots, stats.awayShots))
                StatCompareRow("ON TARGET", "${stats.homeOnTarget}", "${stats.awayOnTarget}",
                    ratio(stats.homeOnTarget, stats.awayOnTarget))
                StatCompareRow("PASSES", "${stats.homePasses}", "${stats.awayPasses}",
                    ratio(stats.homePasses, stats.awayPasses))
                StatCompareRow("TACKLES", "${stats.homeTackles}", "${stats.awayTackles}",
                    ratio(stats.homeTackles, stats.awayTackles))

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("play_again_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricLime, contentColor = OnElectricLime)
                ) {
                    Text(stringResource(R.string.action_play_again), style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onLobby,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lobby_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChalkWhite)
                ) {
                    Text(stringResource(R.string.action_quit_lobby), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private fun ratio(a: Int, b: Int): Float {
    val sum = a + b
    return if (sum == 0) 0.5f else a.toFloat() / sum
}

@Composable
private fun StatCompareRow(label: String, homeVal: String, awayVal: String, homeFraction: Float) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(homeVal, style = MaterialTheme.typography.labelLarge, color = SkyCyan, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedMint)
            Text(awayVal, style = MaterialTheme.typography.labelLarge, color = CoralCrimson, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { homeFraction.coerceIn(0.05f, 0.95f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = SkyCyan,
            trackColor = CoralCrimson.copy(alpha = 0.7f)
        )
    }
}
