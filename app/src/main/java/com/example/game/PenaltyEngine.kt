package com.example.game

import com.example.model.ClubTeam
import com.example.model.Difficulty
import kotlin.math.abs
import kotlin.random.Random

enum class PenaltyPhase {
    PLAYER_AIM,
    SHOT_IN_FLIGHT,
    ROUND_RESULT,
    KEEPER_READY,
    AI_SHOT_IN_FLIGHT,
    SHOOTOUT_OVER
}

enum class KickOutcome { PENDING, GOAL, SAVED, MISSED }

data class PenaltyState(
    val homeTeam: ClubTeam,
    val awayTeam: ClubTeam,
    val difficulty: Difficulty,
    val round: Int = 1,
    val homeKicks: List<KickOutcome> = emptyList(),
    val awayKicks: List<KickOutcome> = emptyList(),
    val homeScore: Int = 0,
    val awayScore: Int = 0,
    val phase: PenaltyPhase = PenaltyPhase.PLAYER_AIM,
    val phaseTimer: Float = 0f,
    // Aim inside goal: targetX in -1f..1f (left post to right post), targetY in 0f..1f (ground to crossbar)
    val aimX: Float = 0f,
    val aimY: Float = 0.45f,
    val shotPower: Float = 0.72f,
    // Ball normalized progress 0f (penalty spot) to 1f (goal line)
    val ballProgress: Float = 0f,
    val ballX: Float = 0f,
    val ballY: Float = 0f,
    // Keeper dive target (-1f left, 0f center, 1f right) and height
    val keeperX: Float = 0f,
    val keeperDiveTargetX: Float = 0f,
    val statusBanner: String = "AIM YOUR PENALTY",
    val statusSubtext: String = "Tap inside the goal & hit STRIKE",
    val playerWon: Boolean? = null
)

object PenaltyEngine {

    fun create(
        homeTeam: ClubTeam,
        awayTeam: ClubTeam,
        difficulty: Difficulty
    ): PenaltyState {
        return PenaltyState(
            homeTeam = homeTeam,
            awayTeam = awayTeam,
            difficulty = difficulty
        )
    }

    fun setAim(state: PenaltyState, normX: Float, normY: Float): PenaltyState {
        if (state.phase != PenaltyPhase.PLAYER_AIM) return state
        return state.copy(
            aimX = normX.coerceIn(-0.96f, 0.96f),
            aimY = normY.coerceIn(0.08f, 0.95f)
        )
    }

    fun strikePlayerShot(state: PenaltyState, power: Float): PenaltyState {
        if (state.phase != PenaltyPhase.PLAYER_AIM) return state
        val aiDive = chooseAiKeeperDive(state.aimX, state.difficulty)
        val clampedPower = power.coerceIn(0.35f, 1.0f)
        return state.copy(
            phase = PenaltyPhase.SHOT_IN_FLIGHT,
            phaseTimer = 0f,
            shotPower = clampedPower,
            ballProgress = 0f,
            ballX = 0f,
            ballY = 0f,
            keeperX = 0f,
            keeperDiveTargetX = aiDive,
            statusBanner = "",
            statusSubtext = ""
        )
    }

    fun divePlayerKeeper(state: PenaltyState, diveX: Float): PenaltyState {
        if (state.phase != PenaltyPhase.KEEPER_READY) return state
        val aiAimX = (Random.nextFloat() * 1.72f - 0.86f)
        val aiAimY = 0.18f + Random.nextFloat() * 0.68f
        return state.copy(
            phase = PenaltyPhase.AI_SHOT_IN_FLIGHT,
            phaseTimer = 0f,
            aimX = aiAimX,
            aimY = aiAimY,
            shotPower = 0.72f + state.difficulty.shotAccuracy * 0.2f,
            ballProgress = 0f,
            ballX = 0f,
            ballY = 0f,
            keeperX = 0f,
            keeperDiveTargetX = diveX.coerceIn(-0.92f, 0.92f),
            statusBanner = "",
            statusSubtext = ""
        )
    }

    fun step(state: PenaltyState, dt: Float): Pair<PenaltyState, Boolean?> {
        // Returns updated state + optional Boolean (true=goal, false=saved/missed) on resolution tick
        return when (state.phase) {
            PenaltyPhase.PLAYER_AIM, PenaltyPhase.KEEPER_READY, PenaltyPhase.SHOOTOUT_OVER -> {
                state to null
            }

            PenaltyPhase.SHOT_IN_FLIGHT -> {
                val speed = 1.6f + state.shotPower * 1.1f
                val progress = (state.ballProgress + dt * speed).coerceAtMost(1f)
                val keeperPos = state.keeperDiveTargetX * progress.coerceIn(0f, 1f)
                val bx = state.aimX * progress
                val by = state.aimY * progress
                if (progress >= 1f) {
                    val saved = abs(bx - keeperPos) < 0.28f && by < 0.82f
                    val outcome = if (saved) KickOutcome.SAVED else KickOutcome.GOAL
                    val newHomeKicks = state.homeKicks + outcome
                    val newHomeScore = state.homeScore + if (outcome == KickOutcome.GOAL) 1 else 0
                    val next = state.copy(
                        phase = PenaltyPhase.ROUND_RESULT,
                        phaseTimer = 1.45f,
                        ballProgress = 1f,
                        ballX = bx,
                        ballY = by,
                        keeperX = keeperPos,
                        homeKicks = newHomeKicks,
                        homeScore = newHomeScore,
                        statusBanner = if (outcome == KickOutcome.GOAL) "GOAL!" else "SAVED!",
                        statusSubtext = if (outcome == KickOutcome.GOAL) "${state.homeTeam.name} scores!" else "Keeper got a hand to it!"
                    )
                    next to (outcome == KickOutcome.GOAL)
                } else {
                    state.copy(
                        ballProgress = progress,
                        ballX = bx,
                        ballY = by,
                        keeperX = keeperPos
                    ) to null
                }
            }

            PenaltyPhase.AI_SHOT_IN_FLIGHT -> {
                val speed = 1.85f
                val progress = (state.ballProgress + dt * speed).coerceAtMost(1f)
                val keeperPos = state.keeperDiveTargetX * progress.coerceIn(0f, 1f)
                val bx = state.aimX * progress
                val by = state.aimY * progress
                if (progress >= 1f) {
                    val saved = abs(bx - keeperPos) < 0.34f && by < 0.88f
                    val outcome = if (saved) KickOutcome.SAVED else KickOutcome.GOAL
                    val newAwayKicks = state.awayKicks + outcome
                    val newAwayScore = state.awayScore + if (outcome == KickOutcome.GOAL) 1 else 0
                    val next = state.copy(
                        phase = PenaltyPhase.ROUND_RESULT,
                        phaseTimer = 1.45f,
                        ballProgress = 1f,
                        ballX = bx,
                        ballY = by,
                        keeperX = keeperPos,
                        awayKicks = newAwayKicks,
                        awayScore = newAwayScore,
                        statusBanner = if (saved) "GREAT SAVE!" else "AI SCORES",
                        statusSubtext = if (saved) "What a stop!" else "${state.awayTeam.name} converts."
                    )
                    next to (!saved)
                } else {
                    state.copy(
                        ballProgress = progress,
                        ballX = bx,
                        ballY = by,
                        keeperX = keeperPos
                    ) to null
                }
            }

            PenaltyPhase.ROUND_RESULT -> {
                val nextTimer = state.phaseTimer - dt
                if (nextTimer > 0f) {
                    return state.copy(phaseTimer = nextTimer) to null
                }
                val winner = evaluateWinner(state)
                if (winner != null) {
                    return state.copy(
                        phase = PenaltyPhase.SHOOTOUT_OVER,
                        playerWon = winner,
                        statusBanner = if (winner) "SHOOTOUT WIN!" else "DEFEAT",
                        statusSubtext = "${state.homeTeam.shortCode} ${state.homeScore} - ${state.awayScore} ${state.awayTeam.shortCode}"
                    ) to null
                }

                // If home has kicked more than away, now it's keeper save turn
                if (state.homeKicks.size > state.awayKicks.size) {
                    return state.copy(
                        phase = PenaltyPhase.KEEPER_READY,
                        ballProgress = 0f,
                        ballX = 0f,
                        ballY = 0f,
                        keeperX = 0f,
                        keeperDiveTargetX = 0f,
                        statusBanner = "DIVE TO SAVE!",
                        statusSubtext = "Tap Left, Center, or Right in goal"
                    ) to null
                } else {
                    return state.copy(
                        phase = PenaltyPhase.PLAYER_AIM,
                        round = state.homeKicks.size + 1,
                        ballProgress = 0f,
                        ballX = 0f,
                        ballY = 0f,
                        keeperX = 0f,
                        keeperDiveTargetX = 0f,
                        aimX = 0f,
                        aimY = 0.45f,
                        statusBanner = "ROUND ${state.homeKicks.size + 1}",
                        statusSubtext = "Tap goal to aim, then STRIKE"
                    ) to null
                }
            }
        }
    }

    private fun chooseAiKeeperDive(playerAimX: Float, difficulty: Difficulty): Float {
        val readChance = when (difficulty) {
            Difficulty.AMATEUR -> 0.22f
            Difficulty.PRO -> 0.36f
            Difficulty.WORLD_CLASS -> 0.52f
        }
        return if (Random.nextFloat() < readChance) {
            playerAimX.coerceIn(-0.85f, 0.85f)
        } else {
            listOf(-0.72f, 0f, 0.72f).random()
        }
    }

    private fun evaluateWinner(state: PenaltyState): Boolean? {
        val hKicks = state.homeKicks.size
        val aKicks = state.awayKicks.size
        // Standard 5 rounds check (including insurmountable leads)
        if (hKicks <= 5 && aKicks <= 5) {
            val hRem = 5 - hKicks
            val aRem = 5 - aKicks
            if (state.homeScore > state.awayScore + aRem) return true
            if (state.awayScore > state.homeScore + hRem) return false
            if (hKicks == 5 && aKicks == 5 && state.homeScore != state.awayScore) {
                return state.homeScore > state.awayScore
            }
            return null
        }
        // Sudden death after 5 rounds
        if (hKicks == aKicks && state.homeScore != state.awayScore) {
            return state.homeScore > state.awayScore
        }
        return null
    }
}
