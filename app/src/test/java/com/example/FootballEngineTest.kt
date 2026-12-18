package com.example

import com.example.game.FootballEngine
import com.example.game.PenaltyEngine
import com.example.game.PenaltyPhase
import com.example.model.ClubCatalog
import com.example.model.Difficulty
import com.example.model.MatchPhase
import com.example.model.PlayerInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FootballEngineTest {

    @Test
    fun playerMovesWithJoystickInput() {
        var state = FootballEngine.createNewMatch(
            homeTeam = ClubCatalog.teams[0],
            awayTeam = ClubCatalog.teams[1],
            difficulty = Difficulty.PRO,
            durationSeconds = 120
        ).copy(phase = MatchPhase.PLAYING)

        val before = state.players.first { it.id == state.controlledPlayerId }
        repeat(20) {
            state = FootballEngine.step(
                state,
                0.016f,
                PlayerInput(moveX = 1f, moveY = -1f)
            ).state
        }
        val after = state.players.first { it.id == state.controlledPlayerId }
        assertTrue(after.x > before.x)
        assertTrue(after.y < before.y)
    }

    @Test
    fun playerPassesBallToTeammateAndSwitchesControl() {
        val initial = FootballEngine.createNewMatch(
            homeTeam = ClubCatalog.teams[0],
            awayTeam = ClubCatalog.teams[1],
            difficulty = Difficulty.PRO,
            durationSeconds = 120
        ).copy(phase = MatchPhase.PLAYING)

        val controlledId = initial.controlledPlayerId
        val withBall = initial.copy(
            ball = initial.ball.copy(ownerId = controlledId)
        )

        val stepped = FootballEngine.step(
            withBall,
            0.016f,
            PlayerInput(moveX = -1f, moveY = 0f, passPressed = true)
        ).state

        assertEquals(1, stepped.stats.homePasses)
        assertEquals(null, stepped.ball.ownerId)
        assertNotEquals(controlledId, stepped.controlledPlayerId)
    }

    @Test
    fun playerShootsAndScoresIntoTopGoal() {
        val initial = FootballEngine.createNewMatch(
            homeTeam = ClubCatalog.teams[0],
            awayTeam = ClubCatalog.teams[1],
            difficulty = Difficulty.AMATEUR,
            durationSeconds = 120
        ).copy(phase = MatchPhase.PLAYING)

        // Position striker clear in front of goal, away GK moved to side
        val updatedPlayers = initial.players.map { p ->
            when (p.id) {
                "home_fwd" -> p.copy(x = 50f, y = 12f)
                "away_gk" -> p.copy(x = 20f, y = 6.5f)
                else -> p
            }
        }
        var state = initial.copy(
            players = updatedPlayers,
            controlledPlayerId = "home_fwd",
            ball = initial.ball.copy(x = 50f, y = 9.5f, ownerId = "home_fwd"),
            shotCharge = 0.9f,
            isChargingShot = true
        )

        state = FootballEngine.step(
            state,
            0.016f,
            PlayerInput(shootHeld = false, shootReleased = true)
        ).state

        assertEquals(1, state.stats.homeShots)

        repeat(40) {
            state = FootballEngine.step(state, 0.016f, PlayerInput()).state
        }

        assertEquals(1, state.homeScore)
        assertEquals(MatchPhase.GOAL_CELEBRATION, state.phase)
    }

    @Test
    fun penaltyShootoutTransitionsAfterShotAndSave() {
        var pk = PenaltyEngine.create(
            homeTeam = ClubCatalog.teams[0],
            awayTeam = ClubCatalog.teams[1],
            difficulty = Difficulty.PRO
        )
        pk = PenaltyEngine.setAim(pk, 0.7f, 0.75f)
        pk = PenaltyEngine.strikePlayerShot(pk, 0.85f)
        assertEquals(PenaltyPhase.SHOT_IN_FLIGHT, pk.phase)

        repeat(120) {
            pk = PenaltyEngine.step(pk, 0.02f).first
        }
        // After round result completes, it should move to KEEPER_READY
        assertEquals(PenaltyPhase.KEEPER_READY, pk.phase)
    }
}
