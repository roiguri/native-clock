package com.roiguri.burstalarm.model

import com.roiguri.burstalarm.data.preferences.WorkoutTemplatesCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutMathTest {

    @Test
    fun expandSteps_multiCycle_with_prep_rest_and_cycleRest_maps_exercises() {
        val config = WorkoutConfig(
            id = "hiit",
            name = "HIIT",
            prepSec = 10,
            workSec = 40,
            restSec = 20,
            sets = 4,
            cycles = 3,
            cycleRestSec = 60,
            setExercises = listOf("Push-ups", "Squats", "Burpees", "Plank")
        )
        val steps = WorkoutMath.expandSteps(config)
        // 1 prep + 3 cycles * (4 work + 3 rest) + 2 cycle rests = 1 + 21 + 2 = 24 steps
        assertEquals(24, steps.size)
        assertEquals(WorkoutPhaseType.PREP, steps[0].phase)
        assertEquals("Push-ups", steps[0].exerciseName)

        // Total duration: 10 + 3*(4*40 + 3*20) + 2*60 = 10 + 660 + 120 = 790s = 13:10
        assertEquals(790, WorkoutMath.totalDurationSeconds(config))
        assertEquals("13:10", WorkoutMath.formatTotalDuration(790))

        // Cycle 2, Set 2 should repeat "Squats"
        val cycle2Set2 = steps.first {
            it.phase == WorkoutPhaseType.WORK && it.cycleIndex == 2 && it.setIndex == 2
        }
        assertEquals("Squats", cycle2Set2.exerciseName)
    }

    @Test
    fun expandSteps_emom_omits_zero_rest_and_zero_prep() {
        val emom = WorkoutConfig(
            id = "emom",
            name = "EMOM",
            prepSec = 0,
            workSec = 60,
            restSec = 0,
            sets = 10,
            cycles = 1,
            cycleRestSec = 60
        )
        val steps = WorkoutMath.expandSteps(emom)
        assertEquals(10, steps.size)
        assertEquals(600, WorkoutMath.totalDurationSeconds(emom))
        assertEquals("10 sets", WorkoutMath.summaryBadgeText(emom))
    }

    @Test
    fun snapshotAtElapsedMs_tracks_remaining_and_next_exercise() {
        val config = WorkoutConfig(
            prepSec = 5,
            workSec = 30,
            restSec = 15,
            sets = 2,
            cycles = 1,
            setExercises = listOf("Push-ups", "Squats")
        )
        val steps = WorkoutMath.expandSteps(config)
        // At 10s elapsed -> 5s into Set 1 Work (25s remaining), next step is Rest, next work is Squats
        val snap = WorkoutMath.snapshotAtElapsedMs(steps, 10_000L)
        assertNotNull(snap)
        assertEquals(WorkoutPhaseType.WORK, snap!!.step.phase)
        assertEquals("Push-ups", snap.step.exerciseName)
        assertEquals(25_000L, snap.stepRemainingMs)
        assertEquals(WorkoutPhaseType.REST, snap.nextStep?.phase)
        assertEquals("Squats", snap.nextWorkExercise)

        // Past total duration (5 + 30 + 15 + 30 = 80s) -> null (complete)
        assertNull(WorkoutMath.snapshotAtElapsedMs(steps, 80_000L))
    }

    @Test
    fun parseDurationInput_handles_seconds_and_mmss() {
        assertEquals(45, WorkoutMath.parseDurationInput("45"))
        assertEquals(90, WorkoutMath.parseDurationInput("1:30"))
        assertEquals(120, WorkoutMath.parseDurationInput("02:00"))
        assertNull(WorkoutMath.parseDurationInput("1:75"))
        assertNull(WorkoutMath.parseDurationInput("abc"))
    }

    @Test
    fun workoutTemplatesCodec_roundtrips_exercises_and_special_chars() {
        val custom = WorkoutConfig(
            id = "upper_1",
            name = "Upper | Core",
            prepSec = 5,
            workSec = 45,
            restSec = 15,
            sets = 3,
            cycles = 2,
            cycleRestSec = 90,
            setExercises = listOf("Push-ups, Wide", "Plank", "Pull-ups | Slow")
        )
        val encoded = WorkoutTemplatesCodec.encodeList(listOf(custom))
        val decoded = WorkoutTemplatesCodec.decodeList(encoded)
        assertEquals(1, decoded.size)
        assertEquals(custom, decoded[0])
    }
}
