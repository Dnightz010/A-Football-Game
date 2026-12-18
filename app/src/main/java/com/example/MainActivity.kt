package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.MatchEvent
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.MatchScreen
import com.example.ui.screens.PenaltyShootoutScreen
import com.example.ui.theme.PitchClashTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            PitchClashTheme {
                val gameViewModel: GameViewModel = viewModel()
                val currentScreen by gameViewModel.currentScreen.collectAsStateWithLifecycle()
                val careerStats by gameViewModel.careerStats.collectAsStateWithLifecycle()
                val matchState by gameViewModel.matchState.collectAsStateWithLifecycle()
                val penaltyState by gameViewModel.penaltyState.collectAsStateWithLifecycle()

                val haptic = LocalHapticFeedback.current
                LaunchedEffect(Unit) {
                    gameViewModel.hapticEvents.collect { event ->
                        when (event) {
                            MatchEvent.GOAL,
                            MatchEvent.POWER_SHOT,
                            MatchEvent.POST_HIT,
                            MatchEvent.TACKLE -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            MatchEvent.KICK,
                            MatchEvent.SAVE -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            MatchEvent.WHISTLE -> Unit
                        }
                    }
                }

                when (currentScreen) {
                    AppScreen.LOBBY -> {
                        LobbyScreen(
                            careerStats = careerStats,
                            onSelectHomeClub = gameViewModel::selectHomeClub,
                            onSelectAwayClub = gameViewModel::selectAwayClub,
                            onSwapClubs = gameViewModel::swapClubs,
                            onSelectDifficulty = gameViewModel::selectDifficulty,
                            onSelectDuration = gameViewModel::selectDuration,
                            onToggleSound = gameViewModel::toggleSound,
                            onToggleHaptics = gameViewModel::toggleHaptics,
                            onStartMatch = gameViewModel::startQuickMatch,
                            onStartPenaltyShootout = gameViewModel::startPenaltyShootout
                        )
                    }

                    AppScreen.MATCH -> {
                        MatchScreen(
                            matchState = matchState,
                            careerStats = careerStats,
                            onStepFrame = gameViewModel::stepMatchFrame,
                            onMoveInput = gameViewModel::onMoveInput,
                            onPassPressed = gameViewModel::onPassPressed,
                            onShootHoldChanged = gameViewModel::onShootHoldChanged,
                            onTacklePressed = gameViewModel::onTacklePressed,
                            onSwitchPressed = gameViewModel::onSwitchPressed,
                            onTogglePause = { gameViewModel.togglePause() },
                            onRestartMatch = gameViewModel::restartMatch,
                            onToggleSound = gameViewModel::toggleSound,
                            onToggleHaptics = gameViewModel::toggleHaptics,
                            onExitToLobby = gameViewModel::returnToLobby
                        )
                    }

                    AppScreen.PENALTY_SHOOTOUT -> {
                        PenaltyShootoutScreen(
                            penaltyState = penaltyState,
                            onStepFrame = gameViewModel::stepPenaltyFrame,
                            onAim = gameViewModel::onPenaltyAim,
                            onStrike = gameViewModel::onPenaltyStrike,
                            onKeeperDive = gameViewModel::onPenaltyKeeperDive,
                            onRestart = gameViewModel::startPenaltyShootout,
                            onExit = gameViewModel::returnToLobby
                        )
                    }
                }
            }
        }
    }
}
