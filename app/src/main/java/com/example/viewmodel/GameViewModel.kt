package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffectsManager
import com.example.data.CareerStatsRepository
import com.example.game.FootballEngine
import com.example.game.PenaltyEngine
import com.example.game.PenaltyPhase
import com.example.game.PenaltyState
import com.example.model.CareerStats
import com.example.model.ClubCatalog
import com.example.model.ClubTeam
import com.example.model.Difficulty
import com.example.model.MatchDuration
import com.example.model.MatchEvent
import com.example.model.MatchPhase
import com.example.model.MatchState
import com.example.model.PlayerInput
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference

enum class AppScreen {
    LOBBY,
    MATCH,
    PENALTY_SHOOTOUT
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = CareerStatsRepository(application.applicationContext)
    private val soundManager = SoundEffectsManager()

    val careerStats: StateFlow<CareerStats> = statsRepository.statsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = CareerStats()
    )

    private val _currentScreen = MutableStateFlow(AppScreen.LOBBY)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _matchState = MutableStateFlow(FootballEngine.createNewMatch(
        homeTeam = ClubCatalog.teams[0],
        awayTeam = ClubCatalog.teams[1],
        difficulty = Difficulty.PRO,
        durationSeconds = MatchDuration.STANDARD_2M.seconds
    ))
    val matchState: StateFlow<MatchState> = _matchState.asStateFlow()

    private val _penaltyState = MutableStateFlow(PenaltyEngine.create(
        homeTeam = ClubCatalog.teams[0],
        awayTeam = ClubCatalog.teams[1],
        difficulty = Difficulty.PRO
    ))
    val penaltyState: StateFlow<PenaltyState> = _penaltyState.asStateFlow()

    private val _hapticEvents = MutableSharedFlow<MatchEvent>(extraBufferCapacity = 8)
    val hapticEvents: SharedFlow<MatchEvent> = _hapticEvents.asSharedFlow()

    // Live input state for 60fps loop
    private val moveVector = AtomicReference(0f to 0f)
    @Volatile private var passQueued = false
    @Volatile private var shootHeld = false
    @Volatile private var shootReleaseQueued = false
    @Volatile private var tackleQueued = false
    @Volatile private var switchQueued = false
    @Volatile private var matchResultRecorded = false
    @Volatile private var penaltyResultRecorded = false

    init {
        viewModelScope.launch {
            careerStats.collect { stats ->
                soundManager.enabled = stats.soundEnabled
            }
        }
    }

    fun selectHomeClub(club: ClubTeam) {
        viewModelScope.launch {
            statsRepository.updatePreferences(homeClubId = club.id)
        }
    }

    fun selectAwayClub(club: ClubTeam) {
        viewModelScope.launch {
            statsRepository.updatePreferences(awayClubId = club.id)
        }
    }

    fun swapClubs() {
        val s = careerStats.value
        viewModelScope.launch {
            statsRepository.updatePreferences(
                homeClubId = s.awayClubId,
                awayClubId = s.homeClubId
            )
        }
    }

    fun selectDifficulty(difficulty: Difficulty) {
        viewModelScope.launch {
            statsRepository.updatePreferences(difficulty = difficulty)
        }
    }

    fun selectDuration(duration: MatchDuration) {
        viewModelScope.launch {
            statsRepository.updatePreferences(duration = duration)
        }
    }

    fun toggleSound() {
        val next = !careerStats.value.soundEnabled
        soundManager.enabled = next
        viewModelScope.launch {
            statsRepository.updatePreferences(soundEnabled = next)
        }
    }

    fun toggleHaptics() {
        val next = !careerStats.value.hapticsEnabled
        viewModelScope.launch {
            statsRepository.updatePreferences(hapticsEnabled = next)
        }
    }

    fun startQuickMatch() {
        val prefs = careerStats.value
        val home = ClubCatalog.byId(prefs.homeClubId)
        val away = ClubCatalog.byId(prefs.awayClubId)
        clearInputs()
        matchResultRecorded = false
        _matchState.value = FootballEngine.createNewMatch(
            homeTeam = home,
            awayTeam = away,
            difficulty = prefs.preferredDifficulty,
            durationSeconds = prefs.preferredDuration.seconds
        )
        _currentScreen.value = AppScreen.MATCH
    }

    fun restartMatch() {
        val current = _matchState.value
        clearInputs()
        matchResultRecorded = false
        _matchState.value = FootballEngine.createNewMatch(
            homeTeam = current.homeTeam,
            awayTeam = current.awayTeam,
            difficulty = current.difficulty,
            durationSeconds = current.durationSeconds
        )
    }

    fun togglePause(paused: Boolean? = null) {
        val current = _matchState.value
        if (current.phase == MatchPhase.FULL_TIME) return
        val nextPaused = paused ?: !current.isPaused
        _matchState.value = current.copy(isPaused = nextPaused)
    }

    fun startPenaltyShootout() {
        val prefs = careerStats.value
        val home = ClubCatalog.byId(prefs.homeClubId)
        val away = ClubCatalog.byId(prefs.awayClubId)
        penaltyResultRecorded = false
        _penaltyState.value = PenaltyEngine.create(
            homeTeam = home,
            awayTeam = away,
            difficulty = prefs.preferredDifficulty
        )
        _currentScreen.value = AppScreen.PENALTY_SHOOTOUT
    }

    fun returnToLobby() {
        clearInputs()
        _currentScreen.value = AppScreen.LOBBY
    }

    // Player match controls
    fun onMoveInput(dx: Float, dy: Float) {
        moveVector.set(dx to dy)
    }

    fun onPassPressed() {
        passQueued = true
    }

    fun onShootHoldChanged(held: Boolean) {
        if (shootHeld && !held) {
            shootReleaseQueued = true
        }
        shootHeld = held
    }

    fun onTacklePressed() {
        tackleQueued = true
    }

    fun onSwitchPressed() {
        switchQueued = true
    }

    fun stepMatchFrame(dtSeconds: Float) {
        if (_currentScreen.value != AppScreen.MATCH) return
        val (mx, my) = moveVector.get()
        val input = PlayerInput(
            moveX = mx,
            moveY = my,
            passPressed = passQueued,
            shootHeld = shootHeld,
            shootReleased = shootReleaseQueued,
            tacklePressed = tackleQueued,
            switchPressed = switchQueued
        )
        passQueued = false
        shootReleaseQueued = false
        tackleQueued = false
        switchQueued = false

        val result = FootballEngine.step(_matchState.value, dtSeconds, input)
        _matchState.value = result.state

        if (result.events.isNotEmpty()) {
            result.events.forEach { ev ->
                soundManager.play(ev)
                if (careerStats.value.hapticsEnabled) {
                    _hapticEvents.tryEmit(ev)
                }
            }
        }

        if (result.state.phase == MatchPhase.FULL_TIME && !matchResultRecorded) {
            matchResultRecorded = true
            viewModelScope.launch {
                statsRepository.recordMatchResult(
                    homeScore = result.state.homeScore,
                    awayScore = result.state.awayScore
                )
            }
        }
    }

    // Penalty Shootout controls
    fun onPenaltyAim(normX: Float, normY: Float) {
        _penaltyState.value = PenaltyEngine.setAim(_penaltyState.value, normX, normY)
    }

    fun onPenaltyStrike(power: Float) {
        val prevPhase = _penaltyState.value.phase
        _penaltyState.value = PenaltyEngine.strikePlayerShot(_penaltyState.value, power)
        if (prevPhase == PenaltyPhase.PLAYER_AIM) {
            soundManager.play(MatchEvent.POWER_SHOT)
        }
    }

    fun onPenaltyKeeperDive(diveX: Float) {
        val prevPhase = _penaltyState.value.phase
        _penaltyState.value = PenaltyEngine.divePlayerKeeper(_penaltyState.value, diveX)
        if (prevPhase == PenaltyPhase.KEEPER_READY) {
            soundManager.play(MatchEvent.KICK)
        }
    }

    fun stepPenaltyFrame(dtSeconds: Float) {
        if (_currentScreen.value != AppScreen.PENALTY_SHOOTOUT) return
        val (nextState, goalScored) = PenaltyEngine.step(_penaltyState.value, dtSeconds.coerceIn(0.001f, 0.045f))
        _penaltyState.value = nextState

        if (goalScored != null) {
            val ev = if (goalScored) MatchEvent.GOAL else MatchEvent.SAVE
            soundManager.play(ev)
            if (careerStats.value.hapticsEnabled) {
                _hapticEvents.tryEmit(ev)
            }
        }

        if (nextState.phase == PenaltyPhase.SHOOTOUT_OVER && !penaltyResultRecorded) {
            penaltyResultRecorded = true
            viewModelScope.launch {
                statsRepository.recordPenaltyWin(nextState.playerWon == true)
            }
        }
    }

    private fun clearInputs() {
        moveVector.set(0f to 0f)
        passQueued = false
        shootHeld = false
        shootReleaseQueued = false
        tackleQueued = false
        switchQueued = false
    }
}
