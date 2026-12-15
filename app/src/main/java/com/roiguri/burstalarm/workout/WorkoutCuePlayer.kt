package com.roiguri.burstalarm.workout

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import com.roiguri.burstalarm.R
import com.roiguri.burstalarm.model.WorkoutSoundPack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

enum class WorkoutCueType {
    COUNTDOWN_3,
    COUNTDOWN_2,
    COUNTDOWN_1,
    WORK_START,
    REST_START,
    WORKOUT_COMPLETE
}

/**
 * Low-latency (<15 ms) SoundPool engine backed by the approved Classic Race Start,
 * Mirror Rest, and Rising Fanfare WAVs in res/raw/, plus optional Android TTS voice cues
 * with transient music ducking.
 */
class WorkoutCuePlayer(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val attrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(attrs)
        .build()

    private val resToSoundId = ConcurrentHashMap<Int, Int>()
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()

    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady = false

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSoundIds.add(sampleId)
            }
        }
        preloadCues()
    }

    private fun preloadCues() {
        listOf(
            R.raw.cue_race_tick,
            R.raw.cue_race_work,
            R.raw.cue_race_rest,
            R.raw.cue_race_done
        ).forEach { resId ->
            if (!resToSoundId.containsKey(resId)) {
                val id = soundPool.load(appContext, resId, 1)
                if (id > 0) resToSoundId[resId] = id
            }
        }
    }

    private fun rawResFor(cue: WorkoutCueType): Int = when (cue) {
        WorkoutCueType.COUNTDOWN_3,
        WorkoutCueType.COUNTDOWN_2,
        WorkoutCueType.COUNTDOWN_1 -> R.raw.cue_race_tick
        WorkoutCueType.WORK_START -> R.raw.cue_race_work
        WorkoutCueType.REST_START -> R.raw.cue_race_rest
        WorkoutCueType.WORKOUT_COMPLETE -> R.raw.cue_race_done
    }

    fun play(
        pack: WorkoutSoundPack,
        cue: WorkoutCueType,
        vibrate: Boolean = true
    ) {
        if (vibrate) triggerHaptic(cue)
        if (!pack.playBeeps) return

        val resId = rawResFor(cue)
        val id = resToSoundId[resId]
        if (id != null && id in loadedSoundIds) {
            playWithBriefDuck(id, cue)
        } else {
            scope.launch {
                val targetId = resToSoundId[resId] ?: soundPool.load(appContext, resId, 1).also {
                    if (it > 0) resToSoundId[resId] = it
                }
                var waited = 0
                while (targetId !in loadedSoundIds && waited < 400) {
                    delay(20L)
                    waited += 20
                }
                if (targetId in loadedSoundIds) {
                    playWithBriefDuck(targetId, cue)
                }
            }
        }
    }

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        ensureTts {
            if (ttsReady) {
                requestTransientDuck(1200L)
                tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "workout_cue_${System.currentTimeMillis()}")
            }
        }
    }

    fun release() {
        runCatching { soundPool.release() }
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        scope.cancel()
    }

    private fun playWithBriefDuck(soundId: Int, cue: WorkoutCueType) {
        val duckMs = when (cue) {
            WorkoutCueType.COUNTDOWN_3, WorkoutCueType.COUNTDOWN_2, WorkoutCueType.COUNTDOWN_1 -> 200L
            WorkoutCueType.WORK_START, WorkoutCueType.REST_START -> 460L
            WorkoutCueType.WORKOUT_COMPLETE -> 820L
        }
        requestTransientDuck(duckMs)
        soundPool.play(soundId, 1f, 1f, 1, 0, 1.0f)
    }

    private fun requestTransientDuck(durationMs: Long) {
        scope.launch {
            var focusRequest: AudioFocusRequest? = null
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                        .setAudioAttributes(attrs)
                        .setWillPauseWhenDucked(false)
                        .build()
                    audioManager.requestAudioFocus(focusRequest!!)
                } else {
                    @Suppress("DEPRECATION")
                    audioManager.requestAudioFocus(
                        null,
                        AudioManager.STREAM_MUSIC,
                        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                    )
                }
            }
            delay(durationMs)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
                    audioManager.abandonAudioFocusRequest(focusRequest!!)
                } else {
                    @Suppress("DEPRECATION")
                    audioManager.abandonAudioFocus(null)
                }
            }
        }
    }

    private fun ensureTts(onReady: () -> Unit) {
        if (tts != null) {
            onReady()
            return
        }
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.getDefault()
                    tts?.setAudioAttributes(attrs)
                    tts?.setSpeechRate(1.1f)
                    ttsReady = true
                    onReady()
                }
            }
        }
    }

    private fun triggerHaptic(cue: WorkoutCueType) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = when (cue) {
                    WorkoutCueType.COUNTDOWN_3, WorkoutCueType.COUNTDOWN_2, WorkoutCueType.COUNTDOWN_1 ->
                        VibrationEffect.createOneShot(28L, 85)
                    WorkoutCueType.WORK_START ->
                        VibrationEffect.createWaveform(longArrayOf(0L, 80L, 55L, 120L), -1)
                    WorkoutCueType.REST_START ->
                        VibrationEffect.createOneShot(110L, 130)
                    WorkoutCueType.WORKOUT_COMPLETE ->
                        VibrationEffect.createWaveform(longArrayOf(0L, 90L, 60L, 90L, 60L, 200L), -1)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(35L)
            }
        }
    }
}
