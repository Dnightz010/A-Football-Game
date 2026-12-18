package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CareerStats
import com.example.model.Difficulty
import com.example.model.MatchDuration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pitchClashDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pitch_clash_prefs"
)

class CareerStatsRepository(private val context: Context) {

    private object Keys {
        val MATCHES_PLAYED = intPreferencesKey("matches_played")
        val WINS = intPreferencesKey("wins")
        val DRAWS = intPreferencesKey("draws")
        val LOSSES = intPreferencesKey("losses")
        val GOALS_SCORED = intPreferencesKey("goals_scored")
        val GOALS_CONCEDED = intPreferencesKey("goals_conceded")
        val PENALTY_WINS = intPreferencesKey("penalty_wins")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val DURATION = stringPreferencesKey("duration")
        val HOME_CLUB_ID = stringPreferencesKey("home_club_id")
        val AWAY_CLUB_ID = stringPreferencesKey("away_club_id")
    }

    val statsFlow: Flow<CareerStats> = context.pitchClashDataStore.data.map { prefs ->
        val diff = prefs[Keys.DIFFICULTY]?.let { name ->
            Difficulty.entries.firstOrNull { it.name == name }
        } ?: Difficulty.PRO

        val dur = prefs[Keys.DURATION]?.let { name ->
            MatchDuration.entries.firstOrNull { it.name == name }
        } ?: MatchDuration.STANDARD_2M

        CareerStats(
            matchesPlayed = prefs[Keys.MATCHES_PLAYED] ?: 0,
            wins = prefs[Keys.WINS] ?: 0,
            draws = prefs[Keys.DRAWS] ?: 0,
            losses = prefs[Keys.LOSSES] ?: 0,
            goalsScored = prefs[Keys.GOALS_SCORED] ?: 0,
            goalsConceded = prefs[Keys.GOALS_CONCEDED] ?: 0,
            penaltyWins = prefs[Keys.PENALTY_WINS] ?: 0,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            preferredDifficulty = diff,
            preferredDuration = dur,
            homeClubId = prefs[Keys.HOME_CLUB_ID] ?: "emerald_city",
            awayClubId = prefs[Keys.AWAY_CLUB_ID] ?: "crimson_rovers"
        )
    }

    suspend fun recordMatchResult(homeScore: Int, awayScore: Int) {
        context.pitchClashDataStore.edit { prefs ->
            prefs[Keys.MATCHES_PLAYED] = (prefs[Keys.MATCHES_PLAYED] ?: 0) + 1
            prefs[Keys.GOALS_SCORED] = (prefs[Keys.GOALS_SCORED] ?: 0) + homeScore
            prefs[Keys.GOALS_CONCEDED] = (prefs[Keys.GOALS_CONCEDED] ?: 0) + awayScore
            when {
                homeScore > awayScore -> prefs[Keys.WINS] = (prefs[Keys.WINS] ?: 0) + 1
                homeScore < awayScore -> prefs[Keys.LOSSES] = (prefs[Keys.LOSSES] ?: 0) + 1
                else -> prefs[Keys.DRAWS] = (prefs[Keys.DRAWS] ?: 0) + 1
            }
        }
    }

    suspend fun recordPenaltyWin(won: Boolean) {
        if (!won) return
        context.pitchClashDataStore.edit { prefs ->
            prefs[Keys.PENALTY_WINS] = (prefs[Keys.PENALTY_WINS] ?: 0) + 1
        }
    }

    suspend fun updatePreferences(
        difficulty: Difficulty? = null,
        duration: MatchDuration? = null,
        homeClubId: String? = null,
        awayClubId: String? = null,
        soundEnabled: Boolean? = null,
        hapticsEnabled: Boolean? = null
    ) {
        context.pitchClashDataStore.edit { prefs ->
            difficulty?.let { prefs[Keys.DIFFICULTY] = it.name }
            duration?.let { prefs[Keys.DURATION] = it.name }
            homeClubId?.let { prefs[Keys.HOME_CLUB_ID] = it }
            awayClubId?.let { prefs[Keys.AWAY_CLUB_ID] = it }
            soundEnabled?.let { prefs[Keys.SOUND_ENABLED] = it }
            hapticsEnabled?.let { prefs[Keys.HAPTICS_ENABLED] = it }
        }
    }
}
