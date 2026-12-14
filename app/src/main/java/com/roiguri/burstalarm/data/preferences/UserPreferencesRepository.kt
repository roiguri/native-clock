package com.roiguri.burstalarm.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.roiguri.burstalarm.model.BurstPreset
import com.roiguri.burstalarm.model.DialState
import com.roiguri.burstalarm.model.TimeFormatMode
import com.roiguri.burstalarm.model.TimerMath
import com.roiguri.burstalarm.model.TimerPreset
import com.roiguri.burstalarm.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.burstPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "burst_alarm_prefs"
)

data class UserPreferences(
    val enableOneMinPrecision: Boolean = true,
    val showImUpButton: Boolean = false,
    val maxBurstAlarms: Int = 10,
    val lastDialStartMin: Int = 420,
    val lastDialDurationMin: Int = 20,
    val lastDialIntervalMin: Int = 5,
    val presetSlots: List<BurstPreset?> = PresetSlotsCodec.defaultSlots(),
    val hasSeededInitialData: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val timeFormatMode: TimeFormatMode = TimeFormatMode.SYSTEM,
    val alarmSoundUri: String = "",
    val alarmSoundTitle: String = "Default alarm",
    val timerPresetSlots: List<TimerPreset?> = TimerPresetSlotsCodec.defaultSlots(),
    val recentTimerLabels: List<String> = emptyList()
) {
    fun toDialState(): DialState = DialState(
        startMin = lastDialStartMin,
        durationMin = lastDialDurationMin,
        intervalMin = lastDialIntervalMin
    )
}

/**
 * Pure-Kotlin serializer for the fixed 3-slot hybrid presets list.
 * Format: 3 records separated by '\n'; empty slot = "NULL";
 * populated slot = "startMin|count|intervalMin|isPinned|escapedLabel".
 */
object PresetSlotsCodec {
    private const val SLOT_COUNT = 3
    private const val NULL_TOKEN = "NULL"

    fun defaultSlots(): List<BurstPreset?> = listOf(
        BurstPreset(startTimeMinutes = 420, count = 5, intervalMinutes = 5, isPinned = true, label = "Morning"),
        BurstPreset(startTimeMinutes = 390, count = 6, intervalMinutes = 3, isPinned = false),
        BurstPreset(startTimeMinutes = 480, count = 3, intervalMinutes = 10, isPinned = false)
    )

    fun encode(slots: List<BurstPreset?>): String {
        val padded = List(SLOT_COUNT) { idx -> slots.getOrNull(idx) }
        return padded.joinToString("\n") { slot ->
            if (slot == null) {
                NULL_TOKEN
            } else {
                val escapedLabel = escape(slot.label)
                "${slot.startTimeMinutes}|${slot.count}|${slot.intervalMinutes}|${if (slot.isPinned) 1 else 0}|$escapedLabel"
            }
        }
    }

    fun decode(raw: String?): List<BurstPreset?> {
        if (raw.isNullOrBlank()) return defaultSlots()
        val lines = raw.split("\n")
        if (lines.size != SLOT_COUNT) return defaultSlots()
        return lines.map { line ->
            if (line == NULL_TOKEN) {
                null
            } else {
                val parts = line.split("|", limit = 5)
                if (parts.size < 4) return defaultSlots()
                val startMin = parts[0].toIntOrNull() ?: return defaultSlots()
                val count = parts[1].toIntOrNull() ?: return defaultSlots()
                val interval = parts[2].toIntOrNull() ?: return defaultSlots()
                val pinned = parts[3] == "1"
                val label = if (parts.size >= 5) unescape(parts[4]) else ""
                BurstPreset(
                    startTimeMinutes = ((startMin % 1440) + 1440) % 1440,
                    count = count.coerceIn(1, 24),
                    intervalMinutes = interval.coerceIn(1, 60),
                    isPinned = pinned,
                    label = label
                )
            }
        }
    }

    private fun escape(s: String): String = s
        .replace("\\", "\\\\")
        .replace("\n", "\\n")
        .replace("|", "\\p")

    private fun unescape(s: String): String {
        val out = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            if (s[i] == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    '\\' -> out.append('\\')
                    'n' -> out.append('\n')
                    'p' -> out.append('|')
                    else -> out.append(s[i + 1])
                }
                i += 2
            } else {
                out.append(s[i])
                i++
            }
        }
        return out.toString()
    }
}

/**
 * Pure-Kotlin serializer for the 4-slot quick-start timer presets list.
 * Format: 4 records separated by '\n'; empty slot = "NULL";
 * populated slot = "durationSeconds|isPinned|escapedLabel".
 */
object TimerPresetSlotsCodec {
    private const val SLOT_COUNT = 4
    private const val NULL_TOKEN = "NULL"

    fun defaultSlots(): List<TimerPreset?> = listOf(
        TimerPreset(durationSeconds = 60, label = "", isPinned = true),
        TimerPreset(durationSeconds = 300, label = "", isPinned = true),
        TimerPreset(durationSeconds = 600, label = "", isPinned = false),
        TimerPreset(durationSeconds = 900, label = "", isPinned = false)
    )

    fun encode(slots: List<TimerPreset?>): String {
        val padded = List(SLOT_COUNT) { idx -> slots.getOrNull(idx) }
        return padded.joinToString("\n") { slot ->
            if (slot == null) {
                NULL_TOKEN
            } else {
                "${slot.durationSeconds.coerceIn(1, TimerMath.MAX_DURATION_SECONDS)}|${if (slot.isPinned) 1 else 0}|${escape(slot.label)}"
            }
        }
    }

    fun decode(raw: String?): List<TimerPreset?> {
        if (raw.isNullOrBlank()) return defaultSlots()
        val lines = raw.split("\n")
        if (lines.size != SLOT_COUNT) return defaultSlots()
        return lines.map { line ->
            if (line == NULL_TOKEN) {
                null
            } else {
                val parts = line.split("|", limit = 3)
                if (parts.size < 2) return defaultSlots()
                val durationSec = parts[0].toIntOrNull()?.coerceIn(1, TimerMath.MAX_DURATION_SECONDS)
                    ?: return defaultSlots()
                val pinned = parts[1] == "1"
                val label = if (parts.size >= 3) unescape(parts[2]) else ""
                TimerPreset(
                    durationSeconds = durationSec,
                    label = label,
                    isPinned = pinned
                )
            }
        }
    }

    private fun escape(s: String): String = s
        .replace("\\", "\\\\")
        .replace("\n", "\\n")
        .replace("|", "\\p")

    private fun unescape(s: String): String {
        val out = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            if (s[i] == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    '\\' -> out.append('\\')
                    'n' -> out.append('\n')
                    'p' -> out.append('|')
                    else -> out.append(s[i + 1])
                }
                i += 2
            } else {
                out.append(s[i])
                i++
            }
        }
        return out.toString()
    }
}

/**
 * Pure-Kotlin serializer for LRU timer tag autocomplete suggestions.
 */
object RecentTimerLabelsCodec {
    fun encode(tags: List<String>): String = tags
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .take(16)
        .joinToString("\n") { it.replace("\\", "\\\\").replace("\n", "\\n") }

    fun decode(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\n")
            .map { line ->
                val out = StringBuilder(line.length)
                var i = 0
                while (i < line.length) {
                    if (line[i] == '\\' && i + 1 < line.length) {
                        when (line[i + 1]) {
                            '\\' -> out.append('\\')
                            'n' -> out.append('\n')
                            else -> out.append(line[i + 1])
                        }
                        i += 2
                    } else {
                        out.append(line[i])
                        i++
                    }
                }
                out.toString().trim()
            }
            .filter { it.isNotEmpty() }
            .take(16)
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ENABLE_ONE_MIN_PRECISION = booleanPreferencesKey("enable_one_min_precision")
        val SHOW_IM_UP_BUTTON = booleanPreferencesKey("show_im_up_button")
        val MAX_BURST_ALARMS = intPreferencesKey("max_burst_alarms")
        val LAST_DIAL_START_MIN = intPreferencesKey("last_dial_start_min")
        val LAST_DIAL_DURATION_MIN = intPreferencesKey("last_dial_duration_min")
        val LAST_DIAL_INTERVAL_MIN = intPreferencesKey("last_dial_interval_min")
        val PRESET_SLOTS = stringPreferencesKey("preset_slots")
        val HAS_SEEDED_INITIAL_DATA = booleanPreferencesKey("has_seeded_initial_data")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TIME_FORMAT_MODE = stringPreferencesKey("time_format_mode")
        val ALARM_SOUND_URI = stringPreferencesKey("alarm_sound_uri")
        val ALARM_SOUND_TITLE = stringPreferencesKey("alarm_sound_title")
        val TIMER_PRESET_SLOTS = stringPreferencesKey("timer_preset_slots")
        val RECENT_TIMER_LABELS = stringPreferencesKey("recent_timer_labels")
    }

    val preferencesFlow: Flow<UserPreferences> = context.burstPreferencesDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            UserPreferences(
                enableOneMinPrecision = prefs[Keys.ENABLE_ONE_MIN_PRECISION] ?: true,
                showImUpButton = prefs[Keys.SHOW_IM_UP_BUTTON] ?: false,
                maxBurstAlarms = prefs[Keys.MAX_BURST_ALARMS] ?: 10,
                lastDialStartMin = prefs[Keys.LAST_DIAL_START_MIN] ?: 420,
                lastDialDurationMin = prefs[Keys.LAST_DIAL_DURATION_MIN] ?: 20,
                lastDialIntervalMin = prefs[Keys.LAST_DIAL_INTERVAL_MIN] ?: 5,
                presetSlots = PresetSlotsCodec.decode(prefs[Keys.PRESET_SLOTS]),
                hasSeededInitialData = prefs[Keys.HAS_SEEDED_INITIAL_DATA] ?: false,
                themeMode = AppThemeMode.fromStored(prefs[Keys.THEME_MODE]),
                timeFormatMode = TimeFormatMode.fromStored(prefs[Keys.TIME_FORMAT_MODE]),
                alarmSoundUri = prefs[Keys.ALARM_SOUND_URI] ?: "",
                alarmSoundTitle = prefs[Keys.ALARM_SOUND_TITLE] ?: "Default alarm",
                timerPresetSlots = TimerPresetSlotsCodec.decode(prefs[Keys.TIMER_PRESET_SLOTS]),
                recentTimerLabels = RecentTimerLabelsCodec.decode(prefs[Keys.RECENT_TIMER_LABELS])
            )
        }

    suspend fun setEnableOneMinPrecision(enabled: Boolean) {
        context.burstPreferencesDataStore.edit { it[Keys.ENABLE_ONE_MIN_PRECISION] = enabled }
    }

    suspend fun setShowImUpButton(show: Boolean) {
        context.burstPreferencesDataStore.edit { it[Keys.SHOW_IM_UP_BUTTON] = show }
    }

    suspend fun setMaxBurstAlarms(maxAlarms: Int) {
        context.burstPreferencesDataStore.edit { it[Keys.MAX_BURST_ALARMS] = maxAlarms }
    }

    suspend fun saveDialPosition(startMin: Int, durationMin: Int, intervalMin: Int) {
        context.burstPreferencesDataStore.edit {
            it[Keys.LAST_DIAL_START_MIN] = startMin
            it[Keys.LAST_DIAL_DURATION_MIN] = durationMin
            it[Keys.LAST_DIAL_INTERVAL_MIN] = intervalMin
        }
    }

    suspend fun savePresetSlots(slots: List<BurstPreset?>) {
        context.burstPreferencesDataStore.edit {
            it[Keys.PRESET_SLOTS] = PresetSlotsCodec.encode(slots)
        }
    }

    suspend fun updatePresetSlotAtomically(slotIdx: Int, updated: BurstPreset?) {
        context.burstPreferencesDataStore.edit { prefs ->
            val current = PresetSlotsCodec.decode(prefs[Keys.PRESET_SLOTS])
            val next = current.mapIndexed { idx, existing -> if (idx == slotIdx) updated else existing }
            prefs[Keys.PRESET_SLOTS] = PresetSlotsCodec.encode(next)
        }
    }

    suspend fun markInitialDataSeeded() {
        context.burstPreferencesDataStore.edit {
            it[Keys.HAS_SEEDED_INITIAL_DATA] = true
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.burstPreferencesDataStore.edit {
            it[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setTimeFormatMode(mode: TimeFormatMode) {
        context.burstPreferencesDataStore.edit {
            it[Keys.TIME_FORMAT_MODE] = mode.name
        }
    }

    suspend fun setAlarmSound(uri: String, title: String) {
        context.burstPreferencesDataStore.edit {
            it[Keys.ALARM_SOUND_URI] = uri
            it[Keys.ALARM_SOUND_TITLE] = title
        }
    }

    suspend fun updateTimerPresetSlotAtomically(slotIdx: Int, updated: TimerPreset?) {
        context.burstPreferencesDataStore.edit { prefs ->
            val current = TimerPresetSlotsCodec.decode(prefs[Keys.TIMER_PRESET_SLOTS])
            val replaced = current.mapIndexed { idx, existing -> if (idx == slotIdx) updated else existing }
            val sortedNonNull = replaced.filterNotNull().sortedBy { it.durationSeconds }
            val next = List(4) { idx -> sortedNonNull.getOrNull(idx) }
            prefs[Keys.TIMER_PRESET_SLOTS] = TimerPresetSlotsCodec.encode(next)
        }
    }

    suspend fun recordTimerLabel(label: String) {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return
        context.burstPreferencesDataStore.edit { prefs ->
            val current = RecentTimerLabelsCodec.decode(prefs[Keys.RECENT_TIMER_LABELS])
            val next = TimerMath.recordRecentTag(current, trimmed)
            prefs[Keys.RECENT_TIMER_LABELS] = RecentTimerLabelsCodec.encode(next)
        }
    }
}
