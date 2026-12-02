package com.roiguri.burstalarm.alarm

import android.content.Context
import android.media.AudioManager
import kotlin.math.roundToInt

data class AlarmVolumeStatus(
    val currentVolume: Int,
    val maxVolume: Int,
    val minVolume: Int = 0,
    val isStreamMuted: Boolean = false
) {
    val isMuted: Boolean
        get() = maxVolume > 0 && (isStreamMuted || currentVolume <= 0)

    val fraction: Float
        get() = when {
            maxVolume <= 0 -> 1f
            isMuted -> 0f
            else -> (currentVolume.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)
        }

    val percent: Int
        get() = (fraction * 100f).roundToInt().coerceIn(0, 100)

    val isLow: Boolean
        get() = isMuted || (maxVolume > 0 && fraction < LOW_VOLUME_THRESHOLD)

    val headline: String
        get() = when {
            isMuted -> "Alarm volume is muted"
            isLow -> "Alarm volume is low ($percent%)"
            else -> "Alarm volume ($percent%)"
        }

    val explanation: String
        get() = when {
            isMuted -> "Your alarm won't make a sound when it rings. Turn it up so you don't miss your alarm."
            isLow -> "You might sleep through your alarm at this volume. Consider turning it up."
            else -> "Your alarm volume is loud enough to wake you."
        }

    companion object {
        const val LOW_VOLUME_THRESHOLD = 0.50f
        const val RECOMMENDED_VOLUME_FRACTION = 0.75f
    }
}

object AlarmVolumeHelper {

    const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"

    fun evaluate(
        currentVolume: Int,
        maxVolume: Int,
        minVolume: Int = 0,
        isStreamMuted: Boolean = false
    ): AlarmVolumeStatus {
        val safeMax = maxVolume.coerceAtLeast(0)
        // Never clamp currentVolume up to getStreamMinVolume(), since Android can report
        // an unprivileged floor (e.g. "Min: 1 w/o perm: 3") higher than the user's actual volume.
        val safeCurrent = currentVolume.coerceIn(0, safeMax)
        val safeMin = minVolume.coerceIn(0, safeCurrent)
        return AlarmVolumeStatus(
            currentVolume = safeCurrent,
            maxVolume = safeMax,
            minVolume = safeMin,
            isStreamMuted = isStreamMuted
        )
    }

    fun recommendedVolume(maxVolume: Int): Int {
        if (maxVolume <= 0) return 0
        return (maxVolume * AlarmVolumeStatus.RECOMMENDED_VOLUME_FRACTION)
            .roundToInt()
            .coerceIn(1, maxVolume)
    }

    fun check(context: Context): AlarmVolumeStatus {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return AlarmVolumeStatus(currentVolume = 7, maxVolume = 7)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val current = am.getStreamVolume(AudioManager.STREAM_ALARM)
        val muted = runCatching { am.isStreamMute(AudioManager.STREAM_ALARM) }.getOrDefault(false)
        return evaluate(
            currentVolume = current,
            maxVolume = max,
            minVolume = 0,
            isStreamMuted = muted
        )
    }

    fun setAlarmVolume(
        context: Context,
        volume: Int,
        showSystemUi: Boolean = false
    ): AlarmVolumeStatus {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return AlarmVolumeStatus(currentVolume = 7, maxVolume = 7)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val clamped = volume.coerceIn(0, max)
        val flags = if (showSystemUi) AudioManager.FLAG_SHOW_UI else 0
        runCatching {
            am.setStreamVolume(AudioManager.STREAM_ALARM, clamped, flags)
        }.onFailure {
            showSystemAlarmVolumeSlider(context)
        }
        return check(context)
    }

    fun raiseToRecommended(context: Context): AlarmVolumeStatus {
        val current = check(context)
        val target = recommendedVolume(current.maxVolume)
        return setAlarmVolume(context, target, showSystemUi = true)
    }

    fun showSystemAlarmVolumeSlider(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            am.adjustStreamVolume(
                AudioManager.STREAM_ALARM,
                AudioManager.ADJUST_SAME,
                AudioManager.FLAG_SHOW_UI
            )
        }
    }
}
