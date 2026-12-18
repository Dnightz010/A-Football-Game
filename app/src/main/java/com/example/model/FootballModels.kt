package com.example.model

import androidx.compose.ui.graphics.Color

enum class Difficulty(
    val label: String,
    val aiSpeedFactor: Float,
    val aiPressAggression: Float,
    val gkReflex: Float,
    val passAccuracy: Float,
    val shotAccuracy: Float
) {
    AMATEUR(
        label = "Amateur",
        aiSpeedFactor = 0.78f,
        aiPressAggression = 0.45f,
        gkReflex = 0.58f,
        passAccuracy = 0.78f,
        shotAccuracy = 0.65f
    ),
    PRO(
        label = "Pro",
        aiSpeedFactor = 0.92f,
        aiPressAggression = 0.72f,
        gkReflex = 0.78f,
        passAccuracy = 0.90f,
        shotAccuracy = 0.82f
    ),
    WORLD_CLASS(
        label = "World Class",
        aiSpeedFactor = 1.04f,
        aiPressAggression = 0.94f,
        gkReflex = 0.92f,
        passAccuracy = 0.96f,
        shotAccuracy = 0.92f
    )
}

enum class MatchDuration(val seconds: Int, val label: String) {
    SHORT_90S(90, "90s"),
    STANDARD_2M(120, "2m"),
    LONG_3M(180, "3m")
}

data class ClubTeam(
    val id: String,
    val name: String,
    val shortCode: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val gkColor: Color,
    val attackRating: Int,
    val defenseRating: Int,
    val speedRating: Int,
    val motto: String
)

object ClubCatalog {
    val teams = listOf(
        ClubTeam(
            id = "emerald_city",
            name = "Emerald City",
            shortCode = "EMC",
            primaryColor = Color(0xFF00E676),
            secondaryColor = Color(0xFF063D24),
            gkColor = Color(0xFFFFCA28),
            attackRating = 86,
            defenseRating = 84,
            speedRating = 88,
            motto = "Own the Floodlights"
        ),
        ClubTeam(
            id = "crimson_rovers",
            name = "Crimson Rovers",
            shortCode = "CRM",
            primaryColor = Color(0xFFFF4D5A),
            secondaryColor = Color(0xFF3E0910),
            gkColor = Color(0xFF38BDF8),
            attackRating = 88,
            defenseRating = 81,
            speedRating = 86,
            motto = "Relentless Press"
        ),
        ClubTeam(
            id = "cobalt_united",
            name = "Cobalt United",
            shortCode = "COB",
            primaryColor = Color(0xFF38BDF8),
            secondaryColor = Color(0xFF07253B),
            gkColor = Color(0xFFFF7043),
            attackRating = 84,
            defenseRating = 88,
            speedRating = 84,
            motto = "Steel & Precision"
        ),
        ClubTeam(
            id = "solaris_fc",
            name = "Solaris FC",
            shortCode = "SOL",
            primaryColor = Color(0xFFFFB300),
            secondaryColor = Color(0xFF362200),
            gkColor = Color(0xFF26C6DA),
            attackRating = 89,
            defenseRating = 80,
            speedRating = 87,
            motto = "Strike First"
        ),
        ClubTeam(
            id = "volt_athletic",
            name = "Volt Athletic",
            shortCode = "VLT",
            primaryColor = Color(0xFFC8FF2E),
            secondaryColor = Color(0xFF1E2D05),
            gkColor = Color(0xFFEC407A),
            attackRating = 85,
            defenseRating = 83,
            speedRating = 91,
            motto = "Pure Pace"
        ),
        ClubTeam(
            id = "royal_atlas",
            name = "Royal Atlas",
            shortCode = "ROY",
            primaryColor = Color(0xFFA78BFA),
            secondaryColor = Color(0xFF24134A),
            gkColor = Color(0xFF4ADE80),
            attackRating = 87,
            defenseRating = 86,
            speedRating = 83,
            motto = "Tactical Mastery"
        )
    )

    fun byId(id: String): ClubTeam = teams.firstOrNull { it.id == id } ?: teams.first()
}

enum class TeamSide { HOME, AWAY }

enum class PlayerRole { GK, DEF, WING_L, FWD }

data class PitchPlayer(
    val id: String,
    val side: TeamSide,
    val role: PlayerRole,
    val jerseyNumber: Int,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facingAngle: Float = 0f,
    val homeAnchorX: Float,
    val homeAnchorY: Float,
    val tackleTimer: Float = 0f,
    val tackleCooldown: Float = 0f,
    val stunTimer: Float = 0f,
    val gkHoldTimer: Float = 0f,
    val diveDirX: Float = 0f,
    val diveTimer: Float = 0f,
    val stridePhase: Float = 0f
)

data class BallTrailPoint(
    val x: Float,
    val y: Float,
    val z: Float
)

data class BallState(
    val x: Float = 50f,
    val y: Float = 75f,
    val z: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val spin: Float = 0f,
    val rotationDeg: Float = 0f,
    val ownerId: String? = null,
    val lastTouchedSide: TeamSide? = null,
    val pickupLockTimer: Float = 0f,
    val pickupLockPlayerId: String? = null,
    val isPowerShot: Boolean = false,
    val trail: List<BallTrailPoint> = emptyList()
)

data class PitchParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val size: Float,
    val colorValue: Long
)

enum class MatchPhase {
    KICKOFF,
    PLAYING,
    GOAL_CELEBRATION,
    GOLDEN_GOAL_INTRO,
    FULL_TIME
}

enum class MatchEvent {
    WHISTLE,
    KICK,
    POWER_SHOT,
    POST_HIT,
    SAVE,
    TACKLE,
    GOAL
}

data class MatchStats(
    val homeShots: Int = 0,
    val awayShots: Int = 0,
    val homeOnTarget: Int = 0,
    val awayOnTarget: Int = 0,
    val homePasses: Int = 0,
    val awayPasses: Int = 0,
    val homeTackles: Int = 0,
    val awayTackles: Int = 0,
    val homePossessionTicks: Int = 1,
    val awayPossessionTicks: Int = 1
) {
    val homePossessionPct: Int
        get() {
            val total = (homePossessionTicks + awayPossessionTicks).coerceAtLeast(1)
            return ((homePossessionTicks.toFloat() / total) * 100f).toInt().coerceIn(5, 95)
        }
}

data class PlayerInput(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val passPressed: Boolean = false,
    val shootHeld: Boolean = false,
    val shootReleased: Boolean = false,
    val tacklePressed: Boolean = false,
    val switchPressed: Boolean = false
)

data class MatchState(
    val homeTeam: ClubTeam = ClubCatalog.teams[0],
    val awayTeam: ClubTeam = ClubCatalog.teams[1],
    val difficulty: Difficulty = Difficulty.PRO,
    val durationSeconds: Int = 120,
    val timeRemaining: Float = 120f,
    val homeScore: Int = 0,
    val awayScore: Int = 0,
    val players: List<PitchPlayer> = emptyList(),
    val ball: BallState = BallState(),
    val controlledPlayerId: String = "home_fwd",
    val passTargetId: String? = null,
    val shotCharge: Float = 0f,
    val isChargingShot: Boolean = false,
    val phase: MatchPhase = MatchPhase.KICKOFF,
    val phaseTimer: Float = 1.1f,
    val kickoffSide: TeamSide = TeamSide.HOME,
    val lastScoringSide: TeamSide? = null,
    val bannerTitle: String = "KICK OFF",
    val bannerSubtitle: String = "",
    val isGoldenGoal: Boolean = false,
    val isPaused: Boolean = false,
    val netRippleTop: Float = 0f,
    val netRippleBottom: Float = 0f,
    val particles: List<PitchParticle> = emptyList(),
    val stats: MatchStats = MatchStats()
)

data class CareerStats(
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val goalsScored: Int = 0,
    val goalsConceded: Int = 0,
    val penaltyWins: Int = 0,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val preferredDifficulty: Difficulty = Difficulty.PRO,
    val preferredDuration: MatchDuration = MatchDuration.STANDARD_2M,
    val homeClubId: String = "emerald_city",
    val awayClubId: String = "crimson_rovers"
)
