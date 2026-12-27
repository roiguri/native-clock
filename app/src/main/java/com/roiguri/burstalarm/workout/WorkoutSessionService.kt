package com.roiguri.burstalarm.workout

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.runtime.Immutable
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.roiguri.burstalarm.MainActivity
import com.roiguri.burstalarm.NotificationPriorityHelper
import com.roiguri.burstalarm.NotificationPriorityHelper.requestLiveUpdatePromotion
import com.roiguri.burstalarm.R
import com.roiguri.burstalarm.data.preferences.UserPreferencesRepository
import com.roiguri.burstalarm.data.preferences.WorkoutTemplatesCodec
import com.roiguri.burstalarm.model.TimerMath
import com.roiguri.burstalarm.model.WorkoutConfig
import com.roiguri.burstalarm.model.WorkoutMath
import com.roiguri.burstalarm.model.WorkoutPhaseType
import com.roiguri.burstalarm.model.WorkoutSnapshot
import com.roiguri.burstalarm.model.WorkoutSoundPack
import com.roiguri.burstalarm.model.WorkoutStep
import com.roiguri.burstalarm.ui.navigation.BurstDestination
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Immutable
data class WorkoutRunState(
    val config: WorkoutConfig,
    val steps: List<WorkoutStep>,
    val elapsedMs: Long,
    val isPaused: Boolean,
    val isComplete: Boolean
) {
    val snapshot: WorkoutSnapshot?
        get() = if (isComplete) null else WorkoutMath.snapshotAtElapsedMs(steps, elapsedMs)
}

object WorkoutSessionStore {
    private val _runState = MutableStateFlow<WorkoutRunState?>(null)
    val runState: StateFlow<WorkoutRunState?> = _runState.asStateFlow()

    internal fun update(state: WorkoutRunState?) {
        _runState.value = state
    }
}

class WorkoutSessionService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private lateinit var cuePlayer: WorkoutCuePlayer

    private var config: WorkoutConfig = WorkoutTemplatesCodec.defaultConfig()
    private var steps: List<WorkoutStep> = emptyList()
    private var totalDurationMs: Long = 0L
    private var baseElapsedMs: Long = 0L
    private var resumeRealtimeMs: Long = 0L
    private var isPaused: Boolean = false
    private var isComplete: Boolean = false

    private var lastCueStepIndex: Int = -1
    private var lastCountdownSecond: Int = -1
    @Volatile
    private var activeSoundPack: WorkoutSoundPack = WorkoutSoundPack.RACE_BEEPS
    @Volatile
    private var speakExercises: Boolean = false

    override fun onCreate() {
        super.onCreate()
        cuePlayer = WorkoutCuePlayer(applicationContext)
        serviceScope.launch {
            UserPreferencesRepository(applicationContext).preferencesFlow.collectLatest { prefs ->
                activeSoundPack = prefs.workoutSoundPack
                speakExercises = prefs.speakWorkoutExercises
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY
        when (action) {
            ACTION_START -> {
                val encoded = intent.getStringExtra(EXTRA_WORKOUT_CONFIG)
                val parsed = WorkoutTemplatesCodec.decodeOne(encoded) ?: return START_NOT_STICKY
                startNewWorkout(parsed)
            }
            ACTION_PAUSE -> pauseWorkout()
            ACTION_RESUME -> resumeWorkout()
            ACTION_SKIP_PHASE -> skipPhase()
            ACTION_RESTART_SET -> restartCurrentStep()
            ACTION_STOP -> stopWorkout()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        tickJob?.cancel()
        releaseWakeLock()
        cuePlayer.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startNewWorkout(newConfig: WorkoutConfig) {
        tickJob?.cancel()
        config = newConfig
        steps = WorkoutMath.expandSteps(newConfig)
        totalDurationMs = steps.sumOf { it.durationMs }
        baseElapsedMs = 0L
        resumeRealtimeMs = SystemClock.elapsedRealtime()
        isPaused = false
        isComplete = steps.isEmpty()
        lastCueStepIndex = -1
        lastCountdownSecond = -1

        ensureChannel()
        val initialNotif = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                initialNotif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotif)
        }

        if (isComplete) {
            publishState(0L)
            stopSelfSafely()
            return
        }

        acquireWakeLock()
        val firstStep = steps.first()
        lastCueStepIndex = 0
        playPhaseTransitionCue(firstStep, nextWorkExercise = steps.drop(1).firstOrNull { it.phase == WorkoutPhaseType.WORK }?.exerciseName.orEmpty())
        publishState(0L)
        refreshNotification()
        startTicker()
    }

    private fun pauseWorkout() {
        if (isPaused || isComplete || steps.isEmpty()) return
        baseElapsedMs = currentElapsedMs()
        isPaused = true
        tickJob?.cancel()
        releaseWakeLock()
        publishState(baseElapsedMs)
        refreshNotification()
    }

    private fun resumeWorkout() {
        if (!isPaused || isComplete || steps.isEmpty()) return
        resumeRealtimeMs = SystemClock.elapsedRealtime()
        isPaused = false
        acquireWakeLock()
        publishState(baseElapsedMs)
        refreshNotification()
        startTicker()
    }

    private fun skipPhase() {
        if (isComplete || steps.isEmpty()) return
        val snap = WorkoutMath.snapshotAtElapsedMs(steps, currentElapsedMs()) ?: return
        val nextIdx = snap.step.index + 1
        if (nextIdx >= steps.size) {
            completeWorkout()
            return
        }
        val nextStart = WorkoutMath.stepStartElapsedMs(steps, nextIdx)
        baseElapsedMs = nextStart
        resumeRealtimeMs = SystemClock.elapsedRealtime()
        lastCueStepIndex = nextIdx
        lastCountdownSecond = -1
        val nextWorkEx = steps.drop(nextIdx + 1).firstOrNull { it.phase == WorkoutPhaseType.WORK }?.exerciseName.orEmpty()
        playPhaseTransitionCue(steps[nextIdx], nextWorkExercise = nextWorkEx)
        publishState(nextStart)
        refreshNotification()
    }

    private fun restartCurrentStep() {
        if (isComplete || steps.isEmpty()) return
        val snap = WorkoutMath.snapshotAtElapsedMs(steps, currentElapsedMs()) ?: return
        val stepStart = WorkoutMath.stepStartElapsedMs(steps, snap.step.index)
        baseElapsedMs = stepStart
        resumeRealtimeMs = SystemClock.elapsedRealtime()
        lastCountdownSecond = -1
        publishState(stepStart)
        refreshNotification()
    }

    private fun stopWorkout() {
        tickJob?.cancel()
        WorkoutSessionStore.update(null)
        stopSelfSafely()
    }

    private fun completeWorkout() {
        tickJob?.cancel()
        isComplete = true
        isPaused = false
        baseElapsedMs = totalDurationMs
        releaseWakeLock()
        cuePlayer.play(activeSoundPack, WorkoutCueType.WORKOUT_COMPLETE)
        if (activeSoundPack.speakCues || speakExercises) {
            cuePlayer.speak("Workout complete")
        }
        publishState(totalDurationMs)
        refreshNotification()
        // Keep complete notification briefly, or let user dismiss from UI/notification
        stopForeground(STOP_FOREGROUND_DETACH)
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            while (isActive && !isPaused && !isComplete) {
                val elapsed = currentElapsedMs()
                val snap = WorkoutMath.snapshotAtElapsedMs(steps, elapsed)
                if (snap == null) {
                    completeWorkout()
                    break
                }

                // Phase transition cue + notification update right on boundary
                if (snap.step.index != lastCueStepIndex) {
                    lastCueStepIndex = snap.step.index
                    lastCountdownSecond = -1
                    playPhaseTransitionCue(snap.step, snap.nextWorkExercise)
                    refreshNotification()
                }

                // Exact-boundary 3-2-1 countdown ticks (fired within <15ms of visual flip)
                val secLeft = ((snap.stepRemainingMs + 999L) / 1000L).toInt()
                if (secLeft in 1..3 && secLeft != lastCountdownSecond && snap.step.durationSec > secLeft) {
                    lastCountdownSecond = secLeft
                    val tickCue = when (secLeft) {
                        3 -> WorkoutCueType.COUNTDOWN_3
                        2 -> WorkoutCueType.COUNTDOWN_2
                        else -> WorkoutCueType.COUNTDOWN_1
                    }
                    cuePlayer.play(activeSoundPack, tickCue)
                    if (activeSoundPack.speakCues) {
                        cuePlayer.speak(secLeft.toString())
                    }
                }

                publishState(elapsed)

                // Sleep cleanly to the next exact second boundary (capped at 100ms for smooth ring UI)
                val msIntoDisplayedSec = (snap.stepRemainingMs % 1000L).let { if (it == 0L) 1000L else it }
                val sleepMs = minOf(100L, msIntoDisplayedSec).coerceAtLeast(16L)
                delay(sleepMs)
            }
        }
    }

    private fun playPhaseTransitionCue(step: WorkoutStep, nextWorkExercise: String) {
        val shouldSpeak = activeSoundPack.speakCues || speakExercises
        when (step.phase) {
            WorkoutPhaseType.WORK -> {
                cuePlayer.play(activeSoundPack, WorkoutCueType.WORK_START)
                if (shouldSpeak) {
                    val spoken = step.exerciseName.ifBlank { "Work" }
                    cuePlayer.speak(spoken)
                }
            }
            WorkoutPhaseType.REST -> {
                cuePlayer.play(activeSoundPack, WorkoutCueType.REST_START)
                if (shouldSpeak) {
                    val spoken = if (nextWorkExercise.isNotBlank()) "Rest. Next, $nextWorkExercise" else "Rest"
                    cuePlayer.speak(spoken)
                }
            }
            WorkoutPhaseType.CYCLE_REST -> {
                cuePlayer.play(activeSoundPack, WorkoutCueType.REST_START)
                if (shouldSpeak) {
                    val spoken = if (nextWorkExercise.isNotBlank()) "Cycle rest. Next, $nextWorkExercise" else "Cycle rest"
                    cuePlayer.speak(spoken)
                }
            }
            WorkoutPhaseType.PREP -> {
                // Silent start on Prep so only the 3-2-1 countdown into Work plays
                if (shouldSpeak && step.exerciseName.isNotBlank()) {
                    cuePlayer.speak("Get ready. ${step.exerciseName}")
                }
            }
            WorkoutPhaseType.COMPLETE -> {
                cuePlayer.play(activeSoundPack, WorkoutCueType.WORKOUT_COMPLETE)
                if (shouldSpeak) cuePlayer.speak("Workout complete")
            }
        }
    }

    private fun currentElapsedMs(): Long = if (isPaused || isComplete) {
        baseElapsedMs
    } else {
        (baseElapsedMs + (SystemClock.elapsedRealtime() - resumeRealtimeMs)).coerceAtMost(totalDurationMs)
    }

    private fun publishState(elapsedMs: Long) {
        WorkoutSessionStore.update(
            WorkoutRunState(
                config = config,
                steps = steps,
                elapsedMs = elapsedMs,
                isPaused = isPaused,
                isComplete = isComplete
            )
        )
    }

    private fun refreshNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openPending = PendingIntent.getActivity(
            this,
            5300,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_START_DESTINATION, BurstDestination.TIMERS.name)
                putExtra(MainActivity.EXTRA_TIMERS_MODE, "WORKOUT")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPending = buildServiceActionPi(5303, ACTION_STOP)
        val snap = if (isComplete) null else WorkoutMath.snapshotAtElapsedMs(steps, currentElapsedMs())

        if (isComplete || snap == null) {
            val completeViews = RemoteViews(packageName, R.layout.notification_single_action).apply {
                setTextViewText(R.id.notif_title, "${config.name} · Workout Complete")
                setTextViewText(
                    R.id.notif_subtitle,
                    "Finished ${WorkoutMath.formatTotalDuration(WorkoutMath.totalDurationSeconds(config))}"
                )
                setTextViewText(R.id.notif_btn_dismiss, "Dismiss")
                setOnClickPendingIntent(R.id.notif_btn_dismiss, stopPending)
            }
            return NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setColor(NotificationPriorityHelper.accentColor(this))
                .setCustomContentView(completeViews)
                .setCustomBigContentView(completeViews)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(openPending)
                .build()
        }

        val step = snap.step
        val exercisePart = if (step.exerciseName.isNotBlank() && step.phase == WorkoutPhaseType.WORK) {
            " · ${step.exerciseName}"
        } else {
            ""
        }
        val title = "${step.phase.label}$exercisePart"
        val setCycleText = if (step.totalCycles > 1) {
            "Set ${step.setIndex}/${step.totalSets} · Cycle ${step.cycleIndex}/${step.totalCycles}"
        } else {
            "Set ${step.setIndex}/${step.totalSets}"
        }

        val toggleAction = if (isPaused) ACTION_RESUME else ACTION_PAUSE
        val togglePending = buildServiceActionPi(5301, toggleAction)
        val secondaryPending = if (isPaused) stopPending else buildServiceActionPi(5302, ACTION_SKIP_PHASE)
        val secondaryLabel = if (isPaused) "Stop" else "Skip"

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setColor(NotificationPriorityHelper.accentColor(this))
            .setContentTitle(title)
            .setContentText(if (isPaused) "Paused · ${TimerMath.formatCountdown(snap.stepRemainingMs)} · $setCycleText" else "${config.name} · $setCycleText")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setSortKey(NotificationPriorityHelper.SORT_ACTIVE_WORKOUT)
            .setContentIntent(openPending)
            .requestLiveUpdatePromotion(
                shortCriticalText = if (isPaused) TimerMath.formatCountdown(snap.stepRemainingMs) else null
            )
            .addAction(0, if (isPaused) "Resume" else "Pause", togglePending)
            .addAction(0, secondaryLabel, secondaryPending)

        if (!isPaused) {
            builder
                .setWhen(System.currentTimeMillis() + snap.stepRemainingMs)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        } else {
            builder
                .setShowWhen(false)
                .setUsesChronometer(false)
        }

        return builder.build()
    }

    private fun buildServiceActionPi(requestCode: Int, action: String): PendingIntent {
        val intent = Intent(this, WorkoutSessionService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Active Workouts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Live interval countdown and controls during a workout"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "BurstAlarm:WorkoutWakeLock"
        ).apply {
            acquire(2 * 60 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    private fun stopSelfSafely() {
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIFICATION_ID)
        stopSelf()
    }

    companion object {
        const val CHANNEL_ID = "burst_workout_active_v1"
        const val NOTIFICATION_ID = 4301
        const val EXTRA_WORKOUT_CONFIG = "extra_workout_config"

        const val ACTION_START = "com.roiguri.burstalarm.workout.START"
        const val ACTION_PAUSE = "com.roiguri.burstalarm.workout.PAUSE"
        const val ACTION_RESUME = "com.roiguri.burstalarm.workout.RESUME"
        const val ACTION_SKIP_PHASE = "com.roiguri.burstalarm.workout.SKIP_PHASE"
        const val ACTION_RESTART_SET = "com.roiguri.burstalarm.workout.RESTART_SET"
        const val ACTION_STOP = "com.roiguri.burstalarm.workout.STOP"

        fun start(context: Context, config: WorkoutConfig) {
            val intent = Intent(context, WorkoutSessionService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_WORKOUT_CONFIG, WorkoutTemplatesCodec.encodeOne(config))
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, WorkoutSessionService::class.java).apply {
                this.action = action
            }
            runCatching { context.startService(intent) }
        }
    }
}
