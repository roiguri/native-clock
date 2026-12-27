package com.roiguri.burstalarm

import android.content.Context
import android.os.Bundle
import androidx.annotation.ColorInt
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * Shared styling and Android 16 Live Update (Promoted Ongoing) helpers so alarm alerts,
 * upcoming alarms, active timers, and workouts stay pinned at the top of the notification
 * shade with consistent brand color accenting instead of getting buried in generic or
 * silent notification buckets.
 */
object NotificationPriorityHelper {

    const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"
    const val EXTRA_SHORT_CRITICAL_TEXT = "android.shortCriticalText"

    const val SORT_RINGING_ALARM = "00_ringing_alarm"
    const val SORT_RINGING_TIMER = "00_ringing_timer"
    const val SORT_ACTIVE_TIMER = "01_active_timer"
    const val SORT_ACTIVE_WORKOUT = "01_active_workout"
    const val SORT_UPCOMING_ALARM = "02_upcoming_alarm"

    @ColorInt
    fun accentColor(context: Context): Int =
        ContextCompat.getColor(context, R.color.notif_accent)

    /**
     * Requests Android 16 Live Update promotion (top-of-shade pinning, expanded card,
     * and status-bar chip) while staying compatible with standard notifications on
     * earlier Android versions.
     *
     * Note: Promoted notifications must stay on standard templates (no custom RemoteViews)
     * and must NOT call setColorized(true); setColor() is allowed for brand accenting.
     */
    fun NotificationCompat.Builder.requestLiveUpdatePromotion(
        shortCriticalText: String? = null
    ): NotificationCompat.Builder {
        val extras = Bundle().apply {
            putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true)
            if (!shortCriticalText.isNullOrBlank()) {
                putString(EXTRA_SHORT_CRITICAL_TEXT, shortCriticalText)
            }
        }
        return addExtras(extras)
    }
}
