package com.waterrush.gamev1.data

import android.app.ActivityManager
import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.waterrush.gamev1.engine.Levels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("waterrush")

data class SavedGame(val level: Int, val day: Long, val state: String, val seconds: Int)

/** Everything here is on-device only, so coins are not tamper-proof until a server owns them. */
data class Progress(
    val loaded: Boolean = false,
    val coins: Int = 0,
    val stars: Map<Int, Int> = emptyMap(),
    val saved: SavedGame? = null,
    val volume: Float = 0.8f,
    val music: Float = 0.4f,
    val vibrate: Boolean = true,
    val lowGraphics: Boolean = false,
    val symbols: Boolean = false,
    val showBaby: Boolean = true,
    val lastLogin: Long = 0,
    val streak: Int = 0,
    val dailyDone: Long = 0,
    val deepDone: Long = 0,
    /** "level:day" for puzzles whose free hint is spent. */
    val hintsUsed: Set<String> = emptySet(),
) {
    val unlocked get() = minOf((stars.keys.maxOrNull() ?: 0) + 1, Levels.COUNT)
}

private object K {
    val coins = intPreferencesKey("coins")
    val stars = stringPreferencesKey("stars")
    val saved = stringPreferencesKey("saved")
    val volume = floatPreferencesKey("volume")
    val music = floatPreferencesKey("music")
    val vibrate = booleanPreferencesKey("vibrate")
    val low = booleanPreferencesKey("low")
    val symbols = booleanPreferencesKey("symbols")
    val showBaby = booleanPreferencesKey("showBaby")
    val lastLogin = longPreferencesKey("lastLogin")
    val streak = intPreferencesKey("streak")
    val daily = longPreferencesKey("daily")
    val deep = longPreferencesKey("deep")
    val hints = stringSetPreferencesKey("hints")
}

class Store(private val context: Context) {
    val progress: Flow<Progress> = context.dataStore.data.map { read(it) }.flowOn(Dispatchers.Default)

    /** Phones with about 3 GB of RAM or less start in Low graphics; Settings can turn it off. */
    private val weakPhone by lazy {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
        manager.isLowRamDevice || memory.totalMem < 3_500_000_000L
    }

    private fun read(p: Preferences) = Progress(
        loaded = true,
        coins = p[K.coins] ?: 200,
        stars = p[K.stars].orEmpty().split(",").mapNotNull { entry ->
            runCatching {
                val (level, stars) = entry.split(":")
                level.toInt() to stars.toInt().coerceIn(0, 3)
            }.getOrNull()?.takeIf { it.first in 1..Levels.COUNT }
        }.toMap(),
        saved = p[K.saved]?.let { raw ->
            runCatching {
                val s = raw.split("#")
                SavedGame(s[0].toInt(), s[1].toLong(), s[2], s[3].toInt())
            }.getOrNull()
        },
        volume = p[K.volume] ?: 0.8f,
        music = p[K.music] ?: 0.4f,
        vibrate = p[K.vibrate] ?: true,
        lowGraphics = p[K.low] ?: weakPhone,
        symbols = p[K.symbols] ?: false,
        showBaby = p[K.showBaby] ?: true,
        lastLogin = p[K.lastLogin] ?: 0,
        streak = p[K.streak] ?: 0,
        dailyDone = p[K.daily] ?: 0,
        deepDone = p[K.deep] ?: 0,
        hintsUsed = p[K.hints] ?: emptySet(),
    )

    /** Atomic read-modify-write. */
    suspend fun update(change: (Progress) -> Progress) {
        context.dataStore.edit { p ->
            val n = change(read(p))
            p[K.coins] = n.coins
            p[K.stars] = n.stars.entries.joinToString(",") { "${it.key}:${it.value}" }
            val s = n.saved
            if (s == null) p.remove(K.saved) else p[K.saved] = "${s.level}#${s.day}#${s.state}#${s.seconds}"
            p[K.volume] = n.volume
            p[K.music] = n.music
            p[K.vibrate] = n.vibrate
            p[K.low] = n.lowGraphics
            p[K.symbols] = n.symbols
            p[K.showBaby] = n.showBaby
            p[K.lastLogin] = n.lastLogin
            p[K.streak] = n.streak
            p[K.daily] = n.dailyDone
            p[K.deep] = n.deepDone
            p[K.hints] = n.hintsUsed
        }
    }
}
