package com.roiguri.burstalarm.model

import androidx.compose.runtime.Immutable

enum class WorkoutPhaseType(val label: String) {
    PREP("PREP"),
    WORK("WORK"),
    REST("REST"),
    CYCLE_REST("CYCLE REST"),
    COMPLETE("COMPLETE")
}

enum class WorkoutSoundPack(
    val label: String,
    val description: String,
    val playBeeps: Boolean,
    val speakCues: Boolean
) {
    RACE_BEEPS(
        label = "Race Beeps",
        description = "Classic 3-2-1 race start · mirror rest · rising fanfare",
        playBeeps = true,
        speakCues = false
    ),
    BEEPS_AND_VOICE(
        label = "Beeps + Voice",
        description = "Race beeps paired with spoken 3-2-1 & exercise cues",
        playBeeps = true,
        speakCues = true
    ),
    VOICE_ONLY(
        label = "Voice Only",
        description = "Spoken 3-2-1, Work, Rest & exercise reminders",
        playBeeps = false,
        speakCues = true
    );

    companion object {
        fun fromStored(value: String?): WorkoutSoundPack =
            entries.find { it.name == value } ?: RACE_BEEPS
    }
}

@Immutable
data class WorkoutConfig(
    val id: String = "custom",
    val name: String = "Custom",
    val prepSec: Int = 10,
    val workSec: Int = 40,
    val restSec: Int = 20,
    val sets: Int = 4,
    val cycles: Int = 3,
    val cycleRestSec: Int = 60,
    val setExercises: List<String> = emptyList()
) {
    fun exerciseForSet(oneBasedSetIndex: Int): String =
        setExercises.getOrNull(oneBasedSetIndex - 1)?.trim().orEmpty()

    fun activeExerciseList(): List<String> =
        (0 until sets).map { idx -> setExercises.getOrNull(idx)?.trim().orEmpty() }
            .filter { it.isNotEmpty() }
}

@Immutable
data class WorkoutStep(
    val index: Int,
    val phase: WorkoutPhaseType,
    val durationSec: Int,
    val setIndex: Int,
    val totalSets: Int,
    val cycleIndex: Int,
    val totalCycles: Int,
    val exerciseName: String = ""
) {
    val durationMs: Long get() = durationSec * 1000L
}

@Immutable
data class WorkoutSnapshot(
    val step: WorkoutStep,
    val stepRemainingMs: Long,
    val stepElapsedMs: Long,
    val totalElapsedMs: Long,
    val totalDurationMs: Long,
    val nextStep: WorkoutStep?,
    val nextWorkExercise: String
) {
    val stepProgressFraction: Float
        get() {
            val denom = step.durationMs.coerceAtLeast(1000L).toFloat()
            return (stepRemainingMs.toFloat() / denom).coerceIn(0f, 1f)
        }
}

/**
 * Pure-Kotlin workout interval timeline builder, formatting, duration parser, and exercise autocomplete.
 */
object WorkoutMath {
    const val MIN_WORK_SEC = 5
    const val MAX_PHASE_SEC = 59 * 60 + 59
    const val MIN_SETS = 1
    const val MAX_SETS = 50
    const val MIN_CYCLES = 1
    const val MAX_CYCLES = 20

    fun expandSteps(config: WorkoutConfig): List<WorkoutStep> {
        val safeSets = config.sets.coerceIn(MIN_SETS, MAX_SETS)
        val safeCycles = config.cycles.coerceIn(MIN_CYCLES, MAX_CYCLES)
        val safeWork = config.workSec.coerceIn(MIN_WORK_SEC, MAX_PHASE_SEC)
        val safeRest = config.restSec.coerceIn(0, MAX_PHASE_SEC)
        val safePrep = config.prepSec.coerceIn(0, MAX_PHASE_SEC)
        val safeCycleRest = config.cycleRestSec.coerceIn(0, MAX_PHASE_SEC)

        val steps = mutableListOf<WorkoutStep>()
        fun addStep(phase: WorkoutPhaseType, sec: Int, setIdx: Int, cycleIdx: Int, exercise: String) {
            steps.add(
                WorkoutStep(
                    index = steps.size,
                    phase = phase,
                    durationSec = sec,
                    setIndex = setIdx,
                    totalSets = safeSets,
                    cycleIndex = cycleIdx,
                    totalCycles = safeCycles,
                    exerciseName = exercise
                )
            )
        }

        if (safePrep > 0) {
            addStep(
                phase = WorkoutPhaseType.PREP,
                sec = safePrep,
                setIdx = 1,
                cycleIdx = 1,
                exercise = config.exerciseForSet(1)
            )
        }

        for (cycle in 1..safeCycles) {
            for (set in 1..safeSets) {
                addStep(
                    phase = WorkoutPhaseType.WORK,
                    sec = safeWork,
                    setIdx = set,
                    cycleIdx = cycle,
                    exercise = config.exerciseForSet(set)
                )
                if (set < safeSets && safeRest > 0) {
                    addStep(
                        phase = WorkoutPhaseType.REST,
                        sec = safeRest,
                        setIdx = set,
                        cycleIdx = cycle,
                        exercise = config.exerciseForSet(set + 1)
                    )
                }
            }
            if (cycle < safeCycles && safeCycleRest > 0) {
                addStep(
                    phase = WorkoutPhaseType.CYCLE_REST,
                    sec = safeCycleRest,
                    setIdx = safeSets,
                    cycleIdx = cycle,
                    exercise = config.exerciseForSet(1)
                )
            }
        }
        return steps
    }

    fun totalDurationSeconds(config: WorkoutConfig): Int =
        expandSteps(config).sumOf { it.durationSec }

    fun stepStartElapsedMs(steps: List<WorkoutStep>, targetStepIndex: Int): Long {
        if (steps.isEmpty()) return 0L
        val clamped = targetStepIndex.coerceIn(0, steps.lastIndex)
        var acc = 0L
        for (i in 0 until clamped) {
            acc += steps[i].durationMs
        }
        return acc
    }

    fun snapshotAtElapsedMs(steps: List<WorkoutStep>, elapsedMs: Long): WorkoutSnapshot? {
        if (steps.isEmpty()) return null
        val totalMs = steps.sumOf { it.durationMs }
        val clampedElapsed = elapsedMs.coerceAtLeast(0L)
        if (clampedElapsed >= totalMs) return null

        var cursor = 0L
        for (i in steps.indices) {
            val step = steps[i]
            val stepEnd = cursor + step.durationMs
            if (clampedElapsed < stepEnd) {
                val stepElapsed = clampedElapsed - cursor
                val stepRemaining = (stepEnd - clampedElapsed).coerceAtLeast(0L)
                val nextStep = steps.getOrNull(i + 1)
                val nextWork = steps.drop(i + 1)
                    .firstOrNull { it.phase == WorkoutPhaseType.WORK }
                    ?.exerciseName
                    .orEmpty()
                return WorkoutSnapshot(
                    step = step,
                    stepRemainingMs = stepRemaining,
                    stepElapsedMs = stepElapsed,
                    totalElapsedMs = clampedElapsed,
                    totalDurationMs = totalMs,
                    nextStep = nextStep,
                    nextWorkExercise = nextWork
                )
            }
            cursor = stepEnd
        }
        return null
    }

    fun formatTotalDuration(totalSec: Int): String {
        val clamped = totalSec.coerceAtLeast(0)
        val h = clamped / 3600
        val m = (clamped % 3600) / 60
        val s = clamped % 60
        return if (h > 0) {
            "%d:%02d:%02d".format(h, m, s)
        } else {
            "%d:%02d".format(m, s)
        }
    }

    fun formatCompactDuration(sec: Int): String {
        val clamped = sec.coerceAtLeast(0)
        if (clamped < 60) return "${clamped}s"
        val m = clamped / 60
        val s = clamped % 60
        return "%d:%02d".format(m, s)
    }

    /**
     * Parses direct user keyboard input for duration tiles:
     * - "45" -> 45s
     * - "1:30" or "01:30" -> 90s
     * - "90" -> 90s
     */
    fun parseDurationInput(raw: String): Int? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return if (trimmed.contains(":")) {
            val parts = trimmed.split(":")
            if (parts.size != 2) return null
            val m = parts[0].toIntOrNull() ?: return null
            val s = parts[1].toIntOrNull() ?: return null
            if (m < 0 || s < 0 || s >= 60) return null
            (m * 60 + s).coerceIn(0, MAX_PHASE_SEC)
        } else {
            val sec = trimmed.toIntOrNull() ?: return null
            if (sec < 0) return null
            sec.coerceIn(0, MAX_PHASE_SEC)
        }
    }

    fun summaryBadgeText(config: WorkoutConfig): String = if (config.cycles > 1) {
        "${config.cycles} cycles × ${config.sets} sets"
    } else {
        "${config.sets} ${if (config.sets == 1) "set" else "sets"}"
    }

    fun stepIncrementSeconds(currentSec: Int, deltaSign: Int): Int {
        val step = if (currentSec >= 120 || (currentSec == 120 && deltaSign > 0)) 15 else 5
        return (currentSec + deltaSign * step).coerceIn(0, MAX_PHASE_SEC)
    }

    fun recordRecentExercise(
        existing: List<String>,
        exercise: String,
        maxCount: Int = 20
    ): List<String> = TimerMath.recordRecentTag(existing, exercise, maxCount)

    fun filterExerciseSuggestions(
        query: String,
        recentExercises: List<String>,
        maxCount: Int = 8
    ): List<String> = TimerMath.filterTagSuggestions(query, recentExercises, maxCount)
}
