package com.example.game

import com.example.model.BallState
import com.example.model.BallTrailPoint
import com.example.model.ClubTeam
import com.example.model.Difficulty
import com.example.model.MatchEvent
import com.example.model.MatchPhase
import com.example.model.MatchState
import com.example.model.MatchStats
import com.example.model.PitchParticle
import com.example.model.PitchPlayer
import com.example.model.PlayerInput
import com.example.model.PlayerRole
import com.example.model.TeamSide
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object FootballEngine {
    const val PITCH_WIDTH = 100f
    const val PITCH_HEIGHT = 150f
    const val GOAL_LEFT = 34f
    const val GOAL_RIGHT = 66f
    const val GOAL_CENTER_X = 50f
    const val GOAL_DEPTH = 6.5f
    const val CROSSBAR_HEIGHT = 6.0f
    const val PLAYER_RADIUS = 2.8f
    const val BALL_RADIUS = 1.6f
    const val POST_RADIUS = 1.0f

    private const val BASE_PLAYER_SPEED = 29f
    private const val DRIBBLE_SPEED_FACTOR = 0.88f
    private const val TACKLE_SPEED_BOOST = 1.75f
    private const val BALL_FRICTION_GROUND = 2.6f
    private const val BALL_FRICTION_AIR = 0.55f
    private const val GRAVITY = 42f

    data class StepOutput(
        val state: MatchState,
        val events: List<MatchEvent>
    )

    fun createNewMatch(
        homeTeam: ClubTeam,
        awayTeam: ClubTeam,
        difficulty: Difficulty,
        durationSeconds: Int
    ): MatchState {
        val players = createFormationPlayers(TeamSide.HOME) + createFormationPlayers(TeamSide.AWAY)
        return MatchState(
            homeTeam = homeTeam,
            awayTeam = awayTeam,
            difficulty = difficulty,
            durationSeconds = durationSeconds,
            timeRemaining = durationSeconds.toFloat(),
            players = players,
            ball = BallState(x = PITCH_WIDTH / 2f, y = PITCH_HEIGHT / 2f),
            controlledPlayerId = "home_fwd",
            phase = MatchPhase.KICKOFF,
            phaseTimer = 1.0f,
            kickoffSide = TeamSide.HOME,
            bannerTitle = "KICK OFF",
            bannerSubtitle = "${homeTeam.shortCode} vs ${awayTeam.shortCode}"
        )
    }

    private fun createFormationPlayers(side: TeamSide): List<PitchPlayer> {
        return if (side == TeamSide.HOME) {
            listOf(
                PitchPlayer(
                    id = "home_gk",
                    side = side,
                    role = PlayerRole.GK,
                    jerseyNumber = 1,
                    x = 50f,
                    y = 143.5f,
                    facingAngle = -PI.toFloat() / 2f,
                    homeAnchorX = 50f,
                    homeAnchorY = 143.5f
                ),
                PitchPlayer(
                    id = "home_def",
                    side = side,
                    role = PlayerRole.DEF,
                    jerseyNumber = 4,
                    x = 50f,
                    y = 114f,
                    facingAngle = -PI.toFloat() / 2f,
                    homeAnchorX = 50f,
                    homeAnchorY = 116f
                ),
                PitchPlayer(
                    id = "home_wing",
                    side = side,
                    role = PlayerRole.WING_L,
                    jerseyNumber = 7,
                    x = 26f,
                    y = 90f,
                    facingAngle = -PI.toFloat() / 2f,
                    homeAnchorX = 25f,
                    homeAnchorY = 86f
                ),
                PitchPlayer(
                    id = "home_fwd",
                    side = side,
                    role = PlayerRole.FWD,
                    jerseyNumber = 9,
                    x = 56f,
                    y = 83f,
                    facingAngle = -PI.toFloat() / 2f,
                    homeAnchorX = 68f,
                    homeAnchorY = 70f
                )
            )
        } else {
            listOf(
                PitchPlayer(
                    id = "away_gk",
                    side = side,
                    role = PlayerRole.GK,
                    jerseyNumber = 1,
                    x = 50f,
                    y = 6.5f,
                    facingAngle = PI.toFloat() / 2f,
                    homeAnchorX = 50f,
                    homeAnchorY = 6.5f
                ),
                PitchPlayer(
                    id = "away_def",
                    side = side,
                    role = PlayerRole.DEF,
                    jerseyNumber = 5,
                    x = 50f,
                    y = 36f,
                    facingAngle = PI.toFloat() / 2f,
                    homeAnchorX = 50f,
                    homeAnchorY = 34f
                ),
                PitchPlayer(
                    id = "away_wing",
                    side = side,
                    role = PlayerRole.WING_L,
                    jerseyNumber = 11,
                    x = 74f,
                    y = 60f,
                    facingAngle = PI.toFloat() / 2f,
                    homeAnchorX = 75f,
                    homeAnchorY = 64f
                ),
                PitchPlayer(
                    id = "away_fwd",
                    side = side,
                    role = PlayerRole.FWD,
                    jerseyNumber = 10,
                    x = 44f,
                    y = 67f,
                    facingAngle = PI.toFloat() / 2f,
                    homeAnchorX = 32f,
                    homeAnchorY = 80f
                )
            )
        }
    }

    private fun resetForKickoff(
        state: MatchState,
        kickoffSide: TeamSide
    ): MatchState {
        val basePlayers = createFormationPlayers(TeamSide.HOME) + createFormationPlayers(TeamSide.AWAY)
        val positioned = basePlayers.map { p ->
            if (p.side == kickoffSide && p.role == PlayerRole.FWD) {
                p.copy(
                    x = 50f,
                    y = if (kickoffSide == TeamSide.HOME) 79f else 71f
                )
            } else {
                p
            }
        }
        return state.copy(
            players = positioned,
            ball = BallState(x = PITCH_WIDTH / 2f, y = PITCH_HEIGHT / 2f),
            controlledPlayerId = "home_fwd",
            shotCharge = 0f,
            isChargingShot = false,
            kickoffSide = kickoffSide
        )
    }

    fun step(
        current: MatchState,
        dtRaw: Float,
        input: PlayerInput
    ): StepOutput {
        if (current.isPaused || current.phase == MatchPhase.FULL_TIME) {
            return StepOutput(current, emptyList())
        }

        val dt = dtRaw.coerceIn(0.001f, 0.045f)
        val events = mutableListOf<MatchEvent>()
        var state = updateParticlesAndRipples(current, dt)

        when (state.phase) {
            MatchPhase.KICKOFF, MatchPhase.GOLDEN_GOAL_INTRO -> {
                val nextTimer = state.phaseTimer - dt
                if (nextTimer <= 0f) {
                    events += MatchEvent.WHISTLE
                    state = state.copy(
                        phase = MatchPhase.PLAYING,
                        phaseTimer = 0f,
                        bannerTitle = "",
                        bannerSubtitle = ""
                    )
                } else {
                    state = state.copy(phaseTimer = nextTimer)
                }
                return StepOutput(state, events)
            }

            MatchPhase.GOAL_CELEBRATION -> {
                val ballStep = stepBallPhysics(state, dt, events)
                state = ballStep
                val nextTimer = state.phaseTimer - dt
                if (nextTimer <= 0f) {
                    if (state.isGoldenGoal) {
                        events += MatchEvent.WHISTLE
                        state = state.copy(
                            phase = MatchPhase.FULL_TIME,
                            phaseTimer = 0f,
                            bannerTitle = "GOLDEN GOAL WINNER",
                            bannerSubtitle = ""
                        )
                    } else {
                        val concedeSide = if (state.lastScoringSide == TeamSide.HOME) TeamSide.AWAY else TeamSide.HOME
                        state = resetForKickoff(state, concedeSide).copy(
                            phase = MatchPhase.KICKOFF,
                            phaseTimer = 0.85f,
                            bannerTitle = "KICK OFF",
                            bannerSubtitle = ""
                        )
                    }
                } else {
                    state = state.copy(phaseTimer = nextTimer)
                }
                return StepOutput(state, events)
            }

            MatchPhase.FULL_TIME -> return StepOutput(state, events)

            MatchPhase.PLAYING -> Unit
        }

        // Countdown match clock
        if (!state.isGoldenGoal) {
            val newTime = (state.timeRemaining - dt).coerceAtLeast(0f)
            state = state.copy(timeRemaining = newTime)
            if (newTime <= 0f) {
                if (state.homeScore != state.awayScore) {
                    events += MatchEvent.WHISTLE
                    return StepOutput(
                        state.copy(
                            phase = MatchPhase.FULL_TIME,
                            bannerTitle = "FULL TIME",
                            bannerSubtitle = ""
                        ),
                        events
                    )
                } else {
                    events += MatchEvent.WHISTLE
                    val reset = resetForKickoff(state, TeamSide.HOME).copy(
                        isGoldenGoal = true,
                        phase = MatchPhase.GOLDEN_GOAL_INTRO,
                        phaseTimer = 1.6f,
                        bannerTitle = "GOLDEN GOAL",
                        bannerSubtitle = "NEXT GOAL WINS"
                    )
                    return StepOutput(reset, events)
                }
            }
        }

        // Track possession stats
        val owner = state.players.firstOrNull { it.id == state.ball.ownerId }
        if (owner != null) {
            state = state.copy(
                stats = if (owner.side == TeamSide.HOME) {
                    state.stats.copy(homePossessionTicks = state.stats.homePossessionTicks + 1)
                } else {
                    state.stats.copy(awayPossessionTicks = state.stats.awayPossessionTicks + 1)
                }
            )
        }

        // Handle player switching if requested
        if (input.switchPressed) {
            val switchedId = findBestSwitchTarget(state)
            if (switchedId != null) {
                state = state.copy(controlledPlayerId = switchedId, shotCharge = 0f, isChargingShot = false)
            }
        }

        // Compute pass target highlight for user team
        val controlled = state.players.firstOrNull { it.id == state.controlledPlayerId }
            ?: state.players.first { it.side == TeamSide.HOME && it.role != PlayerRole.GK }
        val homeHasBall = state.ball.ownerId != null && controlled.id == state.ball.ownerId

        val passTarget = if (homeHasBall) {
            findBestPassTarget(controlled, state.players, input.moveX, input.moveY)
        } else null
        state = state.copy(passTargetId = passTarget?.id)

        // Handle user actions (pass, shoot charge/release, tackle)
        if (homeHasBall) {
            if (input.passPressed && passTarget != null) {
                state = executePass(state, controlled, passTarget, events)
            } else if (input.shootHeld) {
                val nextCharge = (state.shotCharge + dt * 1.45f).coerceIn(0f, 1f)
                state = state.copy(shotCharge = nextCharge, isChargingShot = true)
            } else if (input.shootReleased || (state.isChargingShot && !input.shootHeld)) {
                val power = state.shotCharge.coerceAtLeast(0.32f)
                state = executeShot(state, controlled, power, input.moveX, input.moveY, events)
            }
        } else {
            // Reset shot charge if lost ball
            if (state.isChargingShot || state.shotCharge > 0f) {
                state = state.copy(shotCharge = 0f, isChargingShot = false)
            }
            if (input.tacklePressed && controlled.tackleCooldown <= 0f && controlled.stunTimer <= 0f) {
                state = triggerTackle(state, controlled, input.moveX, input.moveY, events)
            }
        }

        // Update all players (Controlled + Home AI + Away AI + Goalkeepers)
        state = updatePlayers(state, dt, input, events)

        // Separate overlapping players
        state = separatePlayers(state)

        // Update ball physics, pickup, GK saves, goalposts, and goal scoring
        state = stepBallPhysics(state, dt, events)

        return StepOutput(state, events)
    }

    private fun updateParticlesAndRipples(state: MatchState, dt: Float): MatchState {
        val updatedParticles = state.particles.mapNotNull { p ->
            val nextLife = p.life - dt
            if (nextLife <= 0f) null
            else p.copy(
                x = p.x + p.vx * dt,
                y = p.y + p.vy * dt,
                vx = p.vx * (1f - 1.8f * dt),
                vy = p.vy * (1f - 1.8f * dt),
                life = nextLife
            )
        }
        return state.copy(
            particles = updatedParticles,
            netRippleTop = (state.netRippleTop - dt * 1.4f).coerceAtLeast(0f),
            netRippleBottom = (state.netRippleBottom - dt * 1.4f).coerceAtLeast(0f)
        )
    }

    private fun findBestSwitchTarget(state: MatchState): String? {
        val bx = state.ball.x
        val by = state.ball.y
        return state.players
            .filter { it.side == TeamSide.HOME && it.role != PlayerRole.GK && it.id != state.controlledPlayerId }
            .minByOrNull { hypot(it.x - bx, it.y - by) }
            ?.id
    }

    private fun findBestPassTarget(
        passer: PitchPlayer,
        players: List<PitchPlayer>,
        aimX: Float,
        aimY: Float
    ): PitchPlayer? {
        val teammates = players.filter { it.side == passer.side && it.id != passer.id }
        val aimMag = hypot(aimX, aimY)
        val dirX = if (aimMag > 0.2f) aimX / aimMag else cos(passer.facingAngle)
        val dirY = if (aimMag > 0.2f) aimY / aimMag else sin(passer.facingAngle)

        return teammates.maxByOrNull { mate ->
            val dx = mate.x - passer.x
            val dy = mate.y - passer.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val dot = (dx / dist) * dirX + (dy / dist) * dirY
            val forwardBonus = if (passer.side == TeamSide.HOME && mate.y < passer.y) 0.25f else if (passer.side == TeamSide.AWAY && mate.y > passer.y) 0.25f else 0f
            val gkPenalty = if (mate.role == PlayerRole.GK) -0.9f else 0f
            val distPenalty = if (dist > 85f) -0.3f else 0f
            dot * 1.3f + forwardBonus + gkPenalty + distPenalty
        }
    }

    private fun executePass(
        state: MatchState,
        passer: PitchPlayer,
        target: PitchPlayer,
        events: MutableList<MatchEvent>
    ): MatchState {
        // Lead target slightly based on velocity
        val dist = hypot(target.x - passer.x, target.y - passer.y).coerceAtLeast(1f)
        val passSpeed = (44f + dist * 0.35f).coerceIn(44f, 76f)
        val travelTime = dist / passSpeed
        val leadX = (target.x + target.vx * travelTime * 0.6f).coerceIn(4f, PITCH_WIDTH - 4f)
        val leadY = (target.y + target.vy * travelTime * 0.6f).coerceIn(4f, PITCH_HEIGHT - 4f)

        val dx = leadX - state.ball.x
        val dy = leadY - state.ball.y
        val len = hypot(dx, dy).coerceAtLeast(0.01f)

        events += MatchEvent.KICK
        val newStats = if (passer.side == TeamSide.HOME) {
            state.stats.copy(homePasses = state.stats.homePasses + 1)
        } else {
            state.stats.copy(awayPasses = state.stats.awayPasses + 1)
        }

        val nextControlled = if (passer.side == TeamSide.HOME && target.role != PlayerRole.GK) {
            target.id
        } else {
            state.controlledPlayerId
        }

        return state.copy(
            ball = state.ball.copy(
                vx = (dx / len) * passSpeed,
                vy = (dy / len) * passSpeed,
                vz = 2.5f,
                ownerId = null,
                lastTouchedSide = passer.side,
                pickupLockTimer = 0.22f,
                pickupLockPlayerId = passer.id,
                isPowerShot = false
            ),
            controlledPlayerId = nextControlled,
            shotCharge = 0f,
            isChargingShot = false,
            stats = newStats
        )
    }

    private fun executeShot(
        state: MatchState,
        shooter: PitchPlayer,
        power: Float,
        aimX: Float,
        aimY: Float,
        events: MutableList<MatchEvent>
    ): MatchState {
        val targetGoalY = if (shooter.side == TeamSide.HOME) 0f else PITCH_HEIGHT
        // Steer left/right corners with joystick X
        val targetX = (GOAL_CENTER_X + aimX * 13.5f).coerceIn(GOAL_LEFT + 1.5f, GOAL_RIGHT - 1.5f)
        val accuracySpread = if (shooter.side == TeamSide.HOME) 1.5f else (1f - state.difficulty.shotAccuracy) * 14f
        val finalTargetX = targetX + (Random.nextFloat() - 0.5f) * accuracySpread

        val dx = finalTargetX - state.ball.x
        val dy = targetGoalY - state.ball.y
        val len = hypot(dx, dy).coerceAtLeast(0.01f)

        val teamAttackBoost = if (shooter.side == TeamSide.HOME) {
            (state.homeTeam.attackRating - 80) * 0.35f
        } else {
            (state.awayTeam.attackRating - 80) * 0.35f
        }
        val shotSpeed = 62f + power * 42f + teamAttackBoost
        val loft = 4f + power * 10f

        events += if (power > 0.65f) MatchEvent.POWER_SHOT else MatchEvent.KICK
        val onTarget = finalTargetX in (GOAL_LEFT - 1f)..(GOAL_RIGHT + 1f)
        val newStats = if (shooter.side == TeamSide.HOME) {
            state.stats.copy(
                homeShots = state.stats.homeShots + 1,
                homeOnTarget = state.stats.homeOnTarget + if (onTarget) 1 else 0
            )
        } else {
            state.stats.copy(
                awayShots = state.stats.awayShots + 1,
                awayOnTarget = state.stats.awayOnTarget + if (onTarget) 1 else 0
            )
        }

        return state.copy(
            ball = state.ball.copy(
                vx = (dx / len) * shotSpeed,
                vy = (dy / len) * shotSpeed,
                vz = loft,
                ownerId = null,
                lastTouchedSide = shooter.side,
                pickupLockTimer = 0.25f,
                pickupLockPlayerId = shooter.id,
                isPowerShot = power > 0.55f
            ),
            shotCharge = 0f,
            isChargingShot = false,
            stats = newStats
        )
    }

    private fun triggerTackle(
        state: MatchState,
        tackler: PitchPlayer,
        aimX: Float,
        aimY: Float,
        events: MutableList<MatchEvent>
    ): MatchState {
        val mag = hypot(aimX, aimY)
        val angle = if (mag > 0.2f) {
            atan2(aimY, aimX)
        } else {
            atan2(state.ball.y - tackler.y, state.ball.x - tackler.x)
        }

        events += MatchEvent.TACKLE
        val updatedPlayers = state.players.map { p ->
            if (p.id == tackler.id) {
                p.copy(
                    facingAngle = angle,
                    tackleTimer = 0.24f,
                    tackleCooldown = 0.72f
                )
            } else p
        }
        return state.copy(players = updatedPlayers)
    }

    private fun updatePlayers(
        state: MatchState,
        dt: Float,
        input: PlayerInput,
        events: MutableList<MatchEvent>
    ): MatchState {
        var nextState = state
        val updatedList = mutableListOf<PitchPlayer>()

        val ballOwner = state.players.firstOrNull { it.id == state.ball.ownerId }
        val closestHomeChaserId = state.players
            .filter { it.side == TeamSide.HOME && it.role != PlayerRole.GK }
            .minByOrNull { hypot(it.x - state.ball.x, it.y - state.ball.y) }?.id
        val closestAwayChaserId = state.players
            .filter { it.side == TeamSide.AWAY && it.role != PlayerRole.GK }
            .minByOrNull { hypot(it.x - state.ball.x, it.y - state.ball.y) }?.id

        for (player in state.players) {
            var p = player.copy(
                tackleTimer = (player.tackleTimer - dt).coerceAtLeast(0f),
                tackleCooldown = (player.tackleCooldown - dt).coerceAtLeast(0f),
                stunTimer = (player.stunTimer - dt).coerceAtLeast(0f),
                gkHoldTimer = (player.gkHoldTimer - dt).coerceAtLeast(0f),
                diveTimer = (player.diveTimer - dt).coerceAtLeast(0f)
            )

            val club = if (p.side == TeamSide.HOME) state.homeTeam else state.awayTeam
            val speedScale = 1f + (club.speedRating - 85) * 0.012f
            val aiScale = if (p.side == TeamSide.AWAY) state.difficulty.aiSpeedFactor else 0.96f
            val isOwner = state.ball.ownerId == p.id

            if (p.role == PlayerRole.GK) {
                val gkResult = updateGoalkeeper(nextState, p, dt, events)
                p = gkResult.first
                nextState = gkResult.second
                updatedList += p
                continue
            }

            if (p.stunTimer > 0f) {
                p = p.copy(
                    vx = p.vx * (1f - 5f * dt),
                    vy = p.vy * (1f - 5f * dt),
                    x = (p.x + p.vx * dt).coerceIn(PLAYER_RADIUS, PITCH_WIDTH - PLAYER_RADIUS),
                    y = (p.y + p.vy * dt).coerceIn(PLAYER_RADIUS, PITCH_HEIGHT - PLAYER_RADIUS)
                )
                updatedList += p
                continue
            }

            var desiredVx = 0f
            var desiredVy = 0f

            if (p.tackleTimer > 0f) {
                val tackleSpeed = BASE_PLAYER_SPEED * speedScale * TACKLE_SPEED_BOOST
                desiredVx = cos(p.facingAngle) * tackleSpeed
                desiredVy = sin(p.facingAngle) * tackleSpeed

                // Check tackle steal on opponent ball carrier
                val carrier = nextState.players.firstOrNull {
                    it.id == nextState.ball.ownerId && it.side != p.side
                }
                if (carrier != null && hypot(carrier.x - p.x, carrier.y - p.y) < PLAYER_RADIUS * 2.5f) {
                    events += MatchEvent.TACKLE
                    val stats = if (p.side == TeamSide.HOME) {
                        nextState.stats.copy(homeTackles = nextState.stats.homeTackles + 1)
                    } else {
                        nextState.stats.copy(awayTackles = nextState.stats.awayTackles + 1)
                    }
                    nextState = nextState.copy(
                        ball = nextState.ball.copy(
                            ownerId = p.id,
                            lastTouchedSide = p.side,
                            vx = 0f,
                            vy = 0f,
                            vz = 0f
                        ),
                        stats = stats,
                        particles = nextState.particles + spawnImpactParticles(p.x, p.y, 0xFFF3F8F5)
                    )
                    // Stagger tackled player in next list update via stun flag
                    updatedList.replaceAll { existing ->
                        if (existing.id == carrier.id) existing.copy(stunTimer = 0.55f) else existing
                    }
                }
            } else if (p.id == state.controlledPlayerId) {
                // Controlled player moves with virtual joystick
                val mag = hypot(input.moveX, input.moveY).coerceAtMost(1f)
                if (mag > 0.08f) {
                    val maxSpeed = BASE_PLAYER_SPEED * speedScale *
                        (if (isOwner) DRIBBLE_SPEED_FACTOR else 1.05f)
                    desiredVx = (input.moveX / mag) * maxSpeed * mag
                    desiredVy = (input.moveY / mag) * maxSpeed * mag
                }
            } else if (isOwner && p.side == TeamSide.AWAY) {
                // AI ball carrier logic: advance toward Home goal, pass if pressed, shoot in range
                val aiDecision = updateAiCarrier(nextState, p, speedScale * aiScale, events)
                desiredVx = aiDecision.first
                desiredVy = aiDecision.second
                nextState = aiDecision.third
            } else {
                // Off-ball AI positioning & pressing
                val isChaser = (p.side == TeamSide.HOME && p.id == closestHomeChaserId) ||
                    (p.side == TeamSide.AWAY && p.id == closestAwayChaserId)

                val target = computeOffBallTarget(
                    player = p,
                    state = nextState,
                    ballOwner = ballOwner,
                    isClosestChaser = isChaser
                )

                val dx = target.first - p.x
                val dy = target.second - p.y
                val dist = hypot(dx, dy)
                if (dist > 1.8f) {
                    val maxSpeed = BASE_PLAYER_SPEED * speedScale * aiScale *
                        (if (isChaser) 0.98f else 0.86f)
                    desiredVx = (dx / dist) * maxSpeed * (dist / 8f).coerceIn(0.35f, 1f)
                    desiredVy = (dy / dist) * maxSpeed * (dist / 8f).coerceIn(0.35f, 1f)
                }

                // AI tackle attempt when pressing Home carrier
                if (p.side == TeamSide.AWAY && isChaser && ballOwner?.side == TeamSide.HOME &&
                    p.tackleCooldown <= 0f && hypot(ballOwner.x - p.x, ballOwner.y - p.y) < 7.2f
                ) {
                    if (Random.nextFloat() < state.difficulty.aiPressAggression * 0.14f) {
                        val angle = atan2(ballOwner.y - p.y, ballOwner.x - p.x)
                        p = p.copy(facingAngle = angle, tackleTimer = 0.22f, tackleCooldown = 1.15f)
                        events += MatchEvent.TACKLE
                    }
                }
            }

            val accel = if (p.tackleTimer > 0f) 18f else 11f
            val nvx = p.vx + (desiredVx - p.vx) * (accel * dt).coerceAtMost(1f)
            val nvy = p.vy + (desiredVy - p.vy) * (accel * dt).coerceAtMost(1f)
            val nx = (p.x + nvx * dt).coerceIn(PLAYER_RADIUS, PITCH_WIDTH - PLAYER_RADIUS)
            val ny = (p.y + nvy * dt).coerceIn(PLAYER_RADIUS, PITCH_HEIGHT - PLAYER_RADIUS)

            val speed = hypot(nvx, nvy)
            val nextAngle = if (speed > 1.5f && p.tackleTimer <= 0f) atan2(nvy, nvx) else p.facingAngle
            val nextStride = (p.stridePhase + speed * dt * 0.45f) % (2f * PI.toFloat())

            updatedList += p.copy(
                x = nx,
                y = ny,
                vx = nvx,
                vy = nvy,
                facingAngle = nextAngle,
                stridePhase = nextStride
            )
        }

        // Apply any stun from tackle to players who were updated earlier in the loop
        val carrierBefore = state.ball.ownerId
        val ownerAfter = nextState.ball.ownerId
        val finalPlayers = if (carrierBefore != null && ownerAfter != null && carrierBefore != ownerAfter) {
            updatedList.map { pl ->
                if (pl.id == carrierBefore && pl.stunTimer == 0f) pl.copy(stunTimer = 0.5f) else pl
            }
        } else {
            updatedList
        }

        return nextState.copy(players = finalPlayers)
    }

    private fun updateGoalkeeper(
        state: MatchState,
        gk: PitchPlayer,
        dt: Float,
        events: MutableList<MatchEvent>
    ): Pair<PitchPlayer, MatchState> {
        var nextState = state
        var p = gk
        val isHome = p.side == TeamSide.HOME
        val boxY = if (isHome) 143.5f else 6.5f
        val reflex = if (isHome) 0.84f else state.difficulty.gkReflex

        // If GK holds the ball, distribute to an open teammate after a brief beat
        if (nextState.ball.ownerId == p.id) {
            val holdTime = p.gkHoldTimer + dt
            if (holdTime >= 0.55f) {
                val target = nextState.players
                    .filter { it.side == p.side && it.role != PlayerRole.GK }
                    .maxByOrNull { mate ->
                        val oppDist = nextState.players
                            .filter { it.side != p.side }
                            .minOfOrNull { hypot(it.x - mate.x, it.y - mate.y) } ?: 50f
                        oppDist
                    }
                if (target != null) {
                    nextState = executePass(nextState, p, target, events)
                }
                p = p.copy(gkHoldTimer = 0f)
            } else {
                p = p.copy(
                    gkHoldTimer = holdTime,
                    x = p.x + (GOAL_CENTER_X - p.x) * 3f * dt,
                    y = boxY
                )
            }
            return p to nextState
        }

        // Check incoming fast shot to trigger a dive
        val ball = nextState.ball
        val ballHeadingToMyGoal = if (isHome) ball.vy > 18f && ball.y > 102f else ball.vy < -18f && ball.y < 48f
        if (ballHeadingToMyGoal && p.diveTimer <= 0f && abs(ball.x - p.x) > 3.5f) {
            val timeToLine = abs(boxY - ball.y) / abs(ball.vy).coerceAtLeast(1f)
            if (timeToLine < 0.55f) {
                val predictedX = (ball.x + ball.vx * timeToLine).coerceIn(GOAL_LEFT + 2f, GOAL_RIGHT - 2f)
                val dir = if (predictedX > p.x) 1f else -1f
                p = p.copy(diveDirX = dir, diveTimer = 0.36f)
            }
        }

        val targetX = if (p.diveTimer > 0f) {
            (p.x + p.diveDirX * 36f * reflex * dt).coerceIn(GOAL_LEFT + 2f, GOAL_RIGHT - 2f)
        } else {
            val desired = ball.x.coerceIn(GOAL_LEFT + 3f, GOAL_RIGHT - 3f)
            val maxMove = 24f * reflex * dt
            val delta = (desired - p.x).coerceIn(-maxMove, maxMove)
            p.x + delta
        }

        val stepForwardY = if (ball.ownerId == null && abs(ball.y - boxY) < 16f && ball.x in (GOAL_LEFT - 4f)..(GOAL_RIGHT + 4f)) {
            if (isHome) (boxY - 5f) else (boxY + 5f)
        } else {
            boxY
        }
        val nextY = p.y + (stepForwardY - p.y) * (6f * dt).coerceAtMost(1f)
        val angle = atan2(ball.y - nextY, ball.x - targetX)

        return p.copy(
            x = targetX,
            y = nextY,
            vx = (targetX - p.x) / dt,
            vy = (nextY - p.y) / dt,
            facingAngle = angle
        ) to nextState
    }

    private fun updateAiCarrier(
        state: MatchState,
        carrier: PitchPlayer,
        speedFactor: Float,
        events: MutableList<MatchEvent>
    ): Triple<Float, Float, MatchState> {
        // Check if within shooting range of Home's goal (y = 150)
        val distToGoal = hypot(GOAL_CENTER_X - carrier.x, PITCH_HEIGHT - carrier.y)
        val nearestHomeDef = state.players
            .filter { it.side == TeamSide.HOME && it.role != PlayerRole.GK }
            .minByOrNull { hypot(it.x - carrier.x, it.y - carrier.y) }
        val defDist = nearestHomeDef?.let { hypot(it.x - carrier.x, it.y - carrier.y) } ?: 99f

        if (distToGoal < 46f && carrier.y > 100f) {
            // Shoot with probability scaled by difficulty
            if (Random.nextFloat() < 0.08f + state.difficulty.shotAccuracy * 0.06f) {
                val cornerAim = if (Random.nextBoolean()) 0.72f else -0.72f
                val shotPower = (0.55f + Random.nextFloat() * 0.35f).coerceIn(0.45f, 0.95f)
                val updated = executeShot(state, carrier, shotPower, cornerAim, 1f, events)
                return Triple(0f, 0f, updated)
            }
        }

        // If pressured tightly, look for an open forward teammate
        if (defDist < 10.5f && Random.nextFloat() < state.difficulty.passAccuracy * 0.12f) {
            val openMate = state.players
                .filter { it.side == TeamSide.AWAY && it.id != carrier.id && it.role != PlayerRole.GK }
                .filter { it.y > carrier.y - 8f }
                .maxByOrNull { mate ->
                    val oppNear = state.players
                        .filter { it.side == TeamSide.HOME }
                        .minOfOrNull { hypot(it.x - mate.x, it.y - mate.y) } ?: 30f
                    oppNear + (mate.y - carrier.y) * 0.4f
                }
            if (openMate != null) {
                val updated = executePass(state, carrier, openMate, events)
                return Triple(0f, 0f, updated)
            }
        }

        // Dribble toward goal while weaving slightly away from nearest defender
        var targetX = GOAL_CENTER_X + (if (carrier.x < 50f) -6f else 6f)
        val targetY = PITCH_HEIGHT - 12f
        if (nearestHomeDef != null && defDist < 15f && nearestHomeDef.y > carrier.y) {
            val evadeSign = if (carrier.x < nearestHomeDef.x) -1f else 1f
            targetX = (carrier.x + evadeSign * 18f).coerceIn(10f, PITCH_WIDTH - 10f)
        }

        val dx = targetX - carrier.x
        val dy = targetY - carrier.y
        val len = hypot(dx, dy).coerceAtLeast(1f)
        val speed = BASE_PLAYER_SPEED * DRIBBLE_SPEED_FACTOR * speedFactor
        return Triple((dx / len) * speed, (dy / len) * speed, state)
    }

    private fun computeOffBallTarget(
        player: PitchPlayer,
        state: MatchState,
        ballOwner: PitchPlayer?,
        isClosestChaser: Boolean
    ): Pair<Float, Float> {
        val bx = state.ball.x
        val by = state.ball.y

        // Team in possession -> make smart attacking support runs
        if (ballOwner?.side == player.side) {
            val pushOffset = if (player.side == TeamSide.HOME) -22f else 22f
            val baseX = when (player.role) {
                PlayerRole.WING_L -> if (bx > 50f) 20f else 34f
                PlayerRole.FWD -> if (bx < 50f) 76f else 62f
                PlayerRole.DEF -> 50f + (bx - 50f) * 0.35f
                PlayerRole.GK -> 50f
            }
            val baseY = when (player.role) {
                PlayerRole.DEF -> if (player.side == TeamSide.HOME) (by + 24f).coerceIn(68f, 122f) else (by - 24f).coerceIn(28f, 82f)
                else -> (by + pushOffset).coerceIn(18f, PITCH_HEIGHT - 18f)
            }
            return baseX to baseY
        }

        // Loose ball or opponent has ball -> closest player presses the ball
        if (isClosestChaser) {
            return bx to by
        }

        // Other teammates fall back into goal-side defensive structure
        val ballShiftX = (bx - 50f) * 0.45f
        val ballShiftY = (by - 75f) * 0.35f
        val tx = (player.homeAnchorX + ballShiftX).coerceIn(12f, PITCH_WIDTH - 12f)
        val ty = (player.homeAnchorY + ballShiftY).coerceIn(18f, PITCH_HEIGHT - 18f)
        return tx to ty
    }

    private fun separatePlayers(state: MatchState): MatchState {
        val arr = state.players.toMutableList()
        val minDist = PLAYER_RADIUS * 2.05f
        for (i in arr.indices) {
            for (j in i + 1 until arr.size) {
                val a = arr[i]
                val b = arr[j]
                val dx = b.x - a.x
                val dy = b.y - a.y
                val dist = hypot(dx, dy)
                if (dist < minDist) {
                    val safeDist = dist.coerceAtLeast(0.01f)
                    val overlap = (minDist - dist) * 0.5f
                    val nx = dx / safeDist
                    val ny = dy / safeDist
                    arr[i] = a.copy(
                        x = (a.x - nx * overlap).coerceIn(PLAYER_RADIUS, PITCH_WIDTH - PLAYER_RADIUS),
                        y = (a.y - ny * overlap).coerceIn(PLAYER_RADIUS, PITCH_HEIGHT - PLAYER_RADIUS)
                    )
                    arr[j] = b.copy(
                        x = (b.x + nx * overlap).coerceIn(PLAYER_RADIUS, PITCH_WIDTH - PLAYER_RADIUS),
                        y = (b.y + ny * overlap).coerceIn(PLAYER_RADIUS, PITCH_HEIGHT - PLAYER_RADIUS)
                    )
                }
            }
        }
        return state.copy(players = arr)
    }

    private fun stepBallPhysics(
        state: MatchState,
        dt: Float,
        events: MutableList<MatchEvent>
    ): MatchState {
        var ball = state.ball
        val nextLockTimer = (ball.pickupLockTimer - dt).coerceAtLeast(0f)
        ball = ball.copy(
            pickupLockTimer = nextLockTimer,
            pickupLockPlayerId = if (nextLockTimer <= 0f) null else ball.pickupLockPlayerId
        )

        val owner = ball.ownerId?.let { id -> state.players.firstOrNull { it.id == id } }
        if (owner != null) {
            // Attach ball smoothly in front of owner's feet
            val dribbleDist = PLAYER_RADIUS + BALL_RADIUS * 0.65f
            val bx = (owner.x + cos(owner.facingAngle) * dribbleDist).coerceIn(BALL_RADIUS, PITCH_WIDTH - BALL_RADIUS)
            val by = (owner.y + sin(owner.facingAngle) * dribbleDist).coerceIn(BALL_RADIUS, PITCH_HEIGHT - BALL_RADIUS)
            val speed = hypot(owner.vx, owner.vy)
            return state.copy(
                ball = ball.copy(
                    x = bx,
                    y = by,
                    z = 0f,
                    vx = owner.vx,
                    vy = owner.vy,
                    vz = 0f,
                    rotationDeg = (ball.rotationDeg + speed * dt * 18f) % 360f,
                    isPowerShot = false,
                    trail = emptyList()
                )
            )
        }

        // Free ball movement
        var nx = ball.x + ball.vx * dt
        var ny = ball.y + ball.vy * dt
        var nz = ball.z + ball.vz * dt
        var nvx = ball.vx
        var nvy = ball.vy
        var nvz = ball.vz - GRAVITY * dt

        if (nz <= 0f) {
            nz = 0f
            nvz = if (abs(nvz) > 6f) -nvz * 0.45f else 0f
            val friction = (1f - BALL_FRICTION_GROUND * dt).coerceAtLeast(0f)
            nvx *= friction
            nvy *= friction
        } else {
            val airDrag = (1f - BALL_FRICTION_AIR * dt).coerceAtLeast(0f)
            nvx *= airDrag
            nvy *= airDrag
        }

        // Check Goalposts (top & bottom)
        val posts = listOf(
            GOAL_LEFT to 0f,
            GOAL_RIGHT to 0f,
            GOAL_LEFT to PITCH_HEIGHT,
            GOAL_RIGHT to PITCH_HEIGHT
        )
        var extraParticles = emptyList<PitchParticle>()
        for ((px, py) in posts) {
            val dx = nx - px
            val dy = ny - py
            val dist = hypot(dx, dy)
            val minD = BALL_RADIUS + POST_RADIUS
            if (dist < minD && nz < CROSSBAR_HEIGHT + 1f) {
                val safeDist = dist.coerceAtLeast(0.01f)
                val normX = dx / safeDist
                val normY = dy / safeDist
                nx = px + normX * minD
                ny = py + normY * minD
                val dot = nvx * normX + nvy * normY
                if (dot < 0f) {
                    nvx = (nvx - 2f * dot * normX) * 0.78f
                    nvy = (nvy - 2f * dot * normY) * 0.78f
                    events += MatchEvent.POST_HIT
                    extraParticles = spawnImpactParticles(px, py, 0xFFFFCA28)
                }
            }
        }

        // Check Goal Scoring (during PLAYING phase)
        if (state.phase == MatchPhase.PLAYING) {
            val inGoalMouthX = nx in (GOAL_LEFT + BALL_RADIUS * 0.4f)..(GOAL_RIGHT - BALL_RADIUS * 0.4f)
            if (inGoalMouthX && ny < -BALL_RADIUS * 0.35f && nz <= CROSSBAR_HEIGHT) {
                // HOME SCORES in top goal!
                return handleGoalScored(
                    state = state.copy(
                        ball = ball.copy(x = nx, y = ny.coerceAtLeast(-GOAL_DEPTH + BALL_RADIUS), z = nz, vx = nvx * 0.35f, vy = nvy * 0.35f)
                    ),
                    scoringSide = TeamSide.HOME,
                    events = events
                )
            }
            if (inGoalMouthX && ny > PITCH_HEIGHT + BALL_RADIUS * 0.35f && nz <= CROSSBAR_HEIGHT) {
                // AWAY SCORES in bottom goal!
                return handleGoalScored(
                    state = state.copy(
                        ball = ball.copy(x = nx, y = ny.coerceAtMost(PITCH_HEIGHT + GOAL_DEPTH - BALL_RADIUS), z = nz, vx = nvx * 0.35f, vy = nvy * 0.35f)
                    ),
                    scoringSide = TeamSide.AWAY,
                    events = events
                )
            }
        }

        // Goal net inner containment during celebration
        if (state.phase == MatchPhase.GOAL_CELEBRATION) {
            if (ny < 0f) {
                nx = nx.coerceIn(GOAL_LEFT + BALL_RADIUS, GOAL_RIGHT - BALL_RADIUS)
                ny = ny.coerceAtLeast(-GOAL_DEPTH + BALL_RADIUS)
                nvx *= 0.8f
                nvy *= 0.8f
            } else if (ny > PITCH_HEIGHT) {
                nx = nx.coerceIn(GOAL_LEFT + BALL_RADIUS, GOAL_RIGHT - BALL_RADIUS)
                ny = ny.coerceAtMost(PITCH_HEIGHT + GOAL_DEPTH - BALL_RADIUS)
                nvx *= 0.8f
                nvy *= 0.8f
            }
        }

        // Cushioned arena wall bounces along sidelines and endlines outside goal mouth
        if (nx < BALL_RADIUS) {
            nx = BALL_RADIUS
            nvx = abs(nvx) * 0.78f
        } else if (nx > PITCH_WIDTH - BALL_RADIUS) {
            nx = PITCH_WIDTH - BALL_RADIUS
            nvx = -abs(nvx) * 0.78f
        }

        val inGoalX = nx in GOAL_LEFT..GOAL_RIGHT
        if (ny < BALL_RADIUS && (!inGoalX || nz > CROSSBAR_HEIGHT)) {
            ny = BALL_RADIUS
            nvy = abs(nvy) * 0.78f
        } else if (ny > PITCH_HEIGHT - BALL_RADIUS && (!inGoalX || nz > CROSSBAR_HEIGHT)) {
            ny = PITCH_HEIGHT - BALL_RADIUS
            nvy = -abs(nvy) * 0.78f
        }

        val ballSpeed = hypot(nvx, nvy)
        val nextTrail = if (ballSpeed > 32f || ball.isPowerShot) {
            (ball.trail + BallTrailPoint(nx, ny, nz)).takeLast(10)
        } else {
            emptyList()
        }

        var nextBall = ball.copy(
            x = nx,
            y = ny,
            z = nz,
            vx = nvx,
            vy = nvy,
            vz = nvz,
            rotationDeg = (ball.rotationDeg + ballSpeed * dt * 16f) % 360f,
            isPowerShot = ball.isPowerShot && ballSpeed > 26f,
            trail = nextTrail
        )

        var nextControlledId = state.controlledPlayerId

        // Check player pickup / GK parry or catch (only during PLAYING)
        if (state.phase == MatchPhase.PLAYING && nz < 5.2f) {
            val interceptor = state.players.firstOrNull { p ->
                val isLocked = nextBall.pickupLockTimer > 0f && nextBall.pickupLockPlayerId == p.id
                if (isLocked || p.stunTimer > 0f) return@firstOrNull false
                val reach = if (p.role == PlayerRole.GK) PLAYER_RADIUS + BALL_RADIUS + 1.5f else PLAYER_RADIUS + BALL_RADIUS + 0.5f
                hypot(p.x - nx, p.y - ny) < reach
            }

            if (interceptor != null) {
                if (interceptor.role == PlayerRole.GK && ballSpeed > 44f) {
                    // Dramatic GK parry or catch based on reflex & shot speed
                    val catchChance = if (interceptor.side == TeamSide.HOME) 0.72f else state.difficulty.gkReflex * 0.75f
                    if (Random.nextFloat() < catchChance) {
                        events += MatchEvent.SAVE
                        nextBall = nextBall.copy(ownerId = interceptor.id, vx = 0f, vy = 0f, vz = 0f, z = 0f, isPowerShot = false, trail = emptyList())
                        extraParticles = extraParticles + spawnImpactParticles(nx, ny, 0xFF38BDF8)
                    } else {
                        // Parried rebound!
                        events += MatchEvent.SAVE
                        val pushY = if (interceptor.side == TeamSide.HOME) -24f else 24f
                        val pushX = (if (nx < 50f) -1f else 1f) * (12f + Random.nextFloat() * 14f)
                        nextBall = nextBall.copy(
                            vx = pushX,
                            vy = pushY,
                            vz = 4f,
                            pickupLockTimer = 0.25f,
                            pickupLockPlayerId = interceptor.id,
                            isPowerShot = false
                        )
                        extraParticles = extraParticles + spawnImpactParticles(nx, ny, 0xFF38BDF8)
                    }
                } else {
                    nextBall = nextBall.copy(
                        ownerId = interceptor.id,
                        lastTouchedSide = interceptor.side,
                        vx = 0f,
                        vy = 0f,
                        vz = 0f,
                        z = 0f,
                        isPowerShot = false,
                        trail = emptyList()
                    )
                    if (interceptor.side == TeamSide.HOME && interceptor.role != PlayerRole.GK) {
                        nextControlledId = interceptor.id
                    }
                }
            }
        }

        return state.copy(
            ball = nextBall,
            controlledPlayerId = nextControlledId,
            particles = state.particles + extraParticles
        )
    }

    private fun handleGoalScored(
        state: MatchState,
        scoringSide: TeamSide,
        events: MutableList<MatchEvent>
    ): MatchState {
        events += MatchEvent.GOAL
        val club = if (scoringSide == TeamSide.HOME) state.homeTeam else state.awayTeam
        val goalX = state.ball.x
        val goalY = if (scoringSide == TeamSide.HOME) 0f else PITCH_HEIGHT
        val confetti = List(36) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = 12f + Random.nextFloat() * 34f
            PitchParticle(
                x = goalX,
                y = goalY,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                life = 0.9f + Random.nextFloat() * 0.7f,
                maxLife = 1.6f,
                size = 1.2f + Random.nextFloat() * 1.4f,
                colorValue = if (it % 2 == 0) 0xFFC8FF2E else 0xFFFFFFFF
            )
        }
        return state.copy(
            homeScore = state.homeScore + if (scoringSide == TeamSide.HOME) 1 else 0,
            awayScore = state.awayScore + if (scoringSide == TeamSide.AWAY) 1 else 0,
            phase = MatchPhase.GOAL_CELEBRATION,
            phaseTimer = 2.0f,
            lastScoringSide = scoringSide,
            bannerTitle = "GOAL!",
            bannerSubtitle = "${club.name.uppercase()} SCORES",
            netRippleTop = if (scoringSide == TeamSide.HOME) 1f else state.netRippleTop,
            netRippleBottom = if (scoringSide == TeamSide.AWAY) 1f else state.netRippleBottom,
            particles = state.particles + confetti,
            shotCharge = 0f,
            isChargingShot = false
        )
    }

    private fun spawnImpactParticles(x: Float, y: Float, colorHex: Long): List<PitchParticle> {
        return List(10) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = 8f + Random.nextFloat() * 18f
            PitchParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                life = 0.35f + Random.nextFloat() * 0.25f,
                maxLife = 0.6f,
                size = 0.8f + Random.nextFloat() * 0.8f,
                colorValue = colorHex
            )
        }
    }
}
