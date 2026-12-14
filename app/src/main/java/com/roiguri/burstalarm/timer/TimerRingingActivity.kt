package com.roiguri.burstalarm.timer

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.roiguri.burstalarm.data.preferences.UserPreferences
import com.roiguri.burstalarm.data.preferences.UserPreferencesRepository
import com.roiguri.burstalarm.ui.theme.BurstAlarmTheme
import com.roiguri.burstalarm.ui.theme.resolveDarkTheme
import com.roiguri.burstalarm.ui.theme.resolveIs24Hour
import com.roiguri.burstalarm.ui.timers.TimerRingingScreen

class TimerRingingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenDisplay()

        val timerId = intent.getLongExtra(TimerIntentExtras.EXTRA_TIMER_ID, -1L)
        val label = intent.getStringExtra(TimerIntentExtras.EXTRA_TIMER_LABEL).orEmpty()
        val prefsRepo = UserPreferencesRepository(applicationContext)

        setContent {
            val prefs by prefsRepo.preferencesFlow.collectAsState(initial = UserPreferences())
            val darkTheme = resolveDarkTheme(prefs.themeMode)
            val is24Hour = resolveIs24Hour(prefs.timeFormatMode, applicationContext)

            BurstAlarmTheme(darkTheme = darkTheme, is24Hour = is24Hour) {
                TimerRingingScreen(
                    label = label,
                    onAddOneMinute = {
                        sendServiceAction(TimerRingingService.ACTION_ADD_ONE_MINUTE, timerId)
                        finish()
                    },
                    onDismiss = {
                        sendServiceAction(TimerRingingService.ACTION_DISMISS_TIMER, timerId)
                        finish()
                    }
                )
            }
        }
    }

    private fun sendServiceAction(action: String, timerId: Long) {
        val intent = Intent(this, TimerRingingService::class.java).apply {
            this.action = action
            putExtra(TimerIntentExtras.EXTRA_TIMER_ID, timerId)
        }
        startService(intent)
    }

    private fun configureLockScreenDisplay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            km.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
