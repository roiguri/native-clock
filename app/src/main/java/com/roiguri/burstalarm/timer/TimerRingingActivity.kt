package com.roiguri.burstalarm.timer

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.roiguri.burstalarm.data.preferences.UserPreferences
import com.roiguri.burstalarm.data.preferences.UserPreferencesRepository
import com.roiguri.burstalarm.ui.theme.BurstAlarmTheme
import com.roiguri.burstalarm.ui.theme.resolveDarkTheme
import com.roiguri.burstalarm.ui.theme.resolveIs24Hour
import com.roiguri.burstalarm.ui.timers.TimerRingingScreen

class TimerRingingActivity : ComponentActivity() {

    private var receiverRegistered = false

    private val closeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == TimerRingingService.ACTION_CLOSE_RINGING_UI) {
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Never show a stale ringing screen if the timer was already dismissed from outside the app.
        if (TimerRingingService.activeRingingTimerId == null) {
            finish()
            return
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        configureLockScreenDisplay()

        ContextCompat.registerReceiver(
            this,
            closeReceiver,
            IntentFilter(TimerRingingService.ACTION_CLOSE_RINGING_UI),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true

        val timerId = intent.getLongExtra(TimerIntentExtras.EXTRA_TIMER_ID, -1L)
        val label = intent.getStringExtra(TimerIntentExtras.EXTRA_TIMER_LABEL).orEmpty()
        val prefsRepo = UserPreferencesRepository(applicationContext)

        setContent {
            val prefs by prefsRepo.preferencesFlow.collectAsState(initial = UserPreferences())
            val darkTheme = resolveDarkTheme(prefs.themeMode)
            val is24Hour = resolveIs24Hour(prefs.timeFormatMode, applicationContext)

            LaunchedEffect(darkTheme) {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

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

    override fun onResume() {
        super.onResume()
        if (TimerRingingService.activeRingingTimerId == null) {
            finish()
        }
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(closeReceiver) }
            receiverRegistered = false
        }
        super.onDestroy()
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
