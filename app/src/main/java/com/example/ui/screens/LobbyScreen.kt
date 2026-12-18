package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CareerStats
import com.example.model.ClubCatalog
import com.example.model.ClubTeam
import com.example.model.Difficulty
import com.example.model.MatchDuration
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.GoldTrophy
import com.example.ui.theme.MutedMint
import com.example.ui.theme.OnElectricLime
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.StadiumSurfaceElevated
import com.example.ui.theme.StadiumSurfaceHigh

@Composable
fun LobbyScreen(
    careerStats: CareerStats,
    onSelectHomeClub: (ClubTeam) -> Unit,
    onSelectAwayClub: (ClubTeam) -> Unit,
    onSwapClubs: () -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onSelectDuration: (MatchDuration) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onStartMatch: () -> Unit,
    onStartPenaltyShootout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val homeClub = ClubCatalog.byId(careerStats.homeClubId)
    val awayClub = ClubCatalog.byId(careerStats.awayClubId)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StadiumNight),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_stadium_hero),
                    contentDescription = "Floodlit football stadium pitch",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    StadiumNight.copy(alpha = 0.45f),
                                    StadiumNight.copy(alpha = 0.25f),
                                    StadiumNight
                                )
                            )
                        )
                )

                // Top audio/haptics toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = ElectricLime.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ElectricLime.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricLime,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("sound_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (careerStats.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = stringResource(R.string.cd_sound_toggle),
                                tint = if (careerStats.soundEnabled) ElectricLime else MutedMint
                            )
                        }
                        IconButton(
                            onClick = onToggleHaptics,
                            modifier = Modifier.testTag("haptics_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = stringResource(R.string.cd_haptics_toggle),
                                tint = if (careerStats.hapticsEnabled) SkyCyan else MutedMint
                            )
                        }
                    }
                }

                // Title at bottom of hero
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.displayMedium,
                        color = ChalkWhite
                    )
                    Text(
                        text = "4v4 Fast-Break Turf Action",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedMint
                    )
                }
            }

            // Primary Action Buttons
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartMatch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("kick_off_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricLime,
                        contentColor = OnElectricLime
                    ),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_quick_match),
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                OutlinedButton(
                    onClick = onStartPenaltyShootout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("penalty_mode_button"),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, SkyCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SkyCyan),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsSoccer,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_penalty_shootout),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Club Matchup Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                colors = CardDefaults.cardColors(containerColor = StadiumSurface),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_your_club),
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricLime
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            ClubBadgeRow(club = homeClub)
                        }

                        IconButton(
                            onClick = onSwapClubs,
                            modifier = Modifier.testTag("swap_clubs_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = stringResource(R.string.cd_swap_teams),
                                tint = MutedMint
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = stringResource(R.string.label_opponent_club),
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralCrimson
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            ClubBadgeRow(club = awayClub, alignEnd = true)
                        }
                    }

                    Text(
                        text = "PICK YOUR CLUB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedMint
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(ClubCatalog.teams, key = { "home_${it.id}" }) { club ->
                            ClubSelectorChip(
                                club = club,
                                selected = club.id == homeClub.id,
                                onClick = { onSelectHomeClub(club) },
                                modifier = Modifier.testTag("home_club_${club.id}")
                            )
                        }
                    }

                    Text(
                        text = "PICK OPPONENT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedMint
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(ClubCatalog.teams, key = { "away_${it.id}" }) { club ->
                            ClubSelectorChip(
                                club = club,
                                selected = club.id == awayClub.id,
                                onClick = { onSelectAwayClub(club) },
                                modifier = Modifier.testTag("away_club_${club.id}")
                            )
                        }
                    }
                }
            }

            // Difficulty & Match Length Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                colors = CardDefaults.cardColors(containerColor = StadiumSurface),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_difficulty),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedMint
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Difficulty.entries.forEach { diff ->
                            val selected = careerStats.preferredDifficulty == diff
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectDifficulty(diff) },
                                label = {
                                    Text(
                                        text = diff.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricLime.copy(alpha = 0.2f),
                                    selectedLabelColor = ElectricLime,
                                    containerColor = StadiumSurfaceElevated,
                                    labelColor = ChalkWhite
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("difficulty_${diff.name}")
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.label_duration),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedMint
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MatchDuration.entries.forEach { dur ->
                            val selected = careerStats.preferredDuration == dur
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectDuration(dur) },
                                label = {
                                    Text(
                                        text = dur.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SkyCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = SkyCyan,
                                    containerColor = StadiumSurfaceElevated,
                                    labelColor = ChalkWhite
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("duration_${dur.name}")
                            )
                        }
                    }
                }
            }

            // Career Stats Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                colors = CardDefaults.cardColors(containerColor = StadiumSurface),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = GoldTrophy,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.label_career_stats),
                            style = MaterialTheme.typography.labelLarge,
                            color = ChalkWhite
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatTile("WINS", careerStats.wins.toString(), ElectricLime)
                        StatTile("DRAWS", careerStats.draws.toString(), SkyCyan)
                        StatTile("LOSSES", careerStats.losses.toString(), CoralCrimson)
                        StatTile("GOALS", careerStats.goalsScored.toString(), GoldTrophy)
                        StatTile("PK WINS", careerStats.penaltyWins.toString(), ChalkWhite)
                    }
                }
            }

            // Controls Quick Guide
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                colors = CardDefaults.cardColors(containerColor = StadiumSurfaceElevated),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_match_controls),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricLime
                    )
                    Text(
                        text = "Left Joystick: Move & dribble • PASS: Feed highlighted teammate • Hold SHOOT: Charge power & aim with joystick • TACKLE / SWITCH: Win possession.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedMint
                    )
                }
            }
        }
    }
}

@Composable
private fun ClubBadgeRow(club: ClubTeam, alignEnd: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
    ) {
        if (!alignEnd) {
            ClubCrest(club = club, size = 34.dp)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
            Text(
                text = club.name,
                style = MaterialTheme.typography.titleMedium,
                color = ChalkWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "ATK ${club.attackRating} • SPD ${club.speedRating}",
                style = MaterialTheme.typography.labelSmall,
                color = MutedMint
            )
        }
        if (alignEnd) {
            Spacer(modifier = Modifier.width(8.dp))
            ClubCrest(club = club, size = 34.dp)
        }
    }
}

@Composable
fun ClubCrest(club: ClubTeam, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(club.secondaryColor)
            .border(2.dp, club.primaryColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = club.shortCode,
            style = MaterialTheme.typography.labelSmall,
            color = club.primaryColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ClubSelectorChip(
    club: ClubTeam,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = if (selected) club.primaryColor.copy(alpha = 0.18f) else StadiumSurfaceHigh,
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) club.primaryColor else OutlineSubtle
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(club.primaryColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = club.shortCode,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) club.primaryColor else ChalkWhite
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedMint
        )
    }
}
