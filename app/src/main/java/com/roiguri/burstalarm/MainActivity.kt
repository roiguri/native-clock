package com.roiguri.burstalarm

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roiguri.burstalarm.ui.BurstApp
import com.roiguri.burstalarm.ui.BurstViewModel
import com.roiguri.burstalarm.ui.navigation.BurstDestination
import com.roiguri.burstalarm.ui.theme.BurstAlarmTheme
import com.roiguri.burstalarm.ui.theme.resolveDarkTheme
import com.roiguri.burstalarm.ui.theme.resolveIs24Hour

class MainActivity : ComponentActivity() {

    private val requestedDestination = mutableStateOf<BurstDestination?>(null)
    private val requestedTimersMode = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleDestinationIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        setContent {
            val vm: BurstViewModel = viewModel()
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            val darkTheme = resolveDarkTheme(prefs.themeMode)
            val is24Hour = resolveIs24Hour(prefs.timeFormatMode, this)

            LaunchedEffect(darkTheme) {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            BurstAlarmTheme(darkTheme = darkTheme, is24Hour = is24Hour) {
                BurstApp(
                    viewModel = vm,
                    requestedDestination = requestedDestination.value,
                    requestedTimersMode = requestedTimersMode.value,
                    onConsumeRequestedDestination = {
                        requestedDestination.value = null
                        requestedTimersMode.value = null
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDestinationIntent(intent)
    }

    private fun handleDestinationIntent(intent: Intent?) {
        val raw = intent?.getStringExtra(EXTRA_START_DESTINATION)
        if (raw != null) {
            BurstDestination.entries.find { it.name == raw }?.let { dest ->
                requestedDestination.value = dest
            }
        }
        val mode = intent?.getStringExtra(EXTRA_TIMERS_MODE)
        if (!mode.isNullOrBlank()) {
            requestedTimersMode.value = mode
        }
    }

    companion object {
        const val EXTRA_START_DESTINATION = "extra_start_destination"
        const val EXTRA_TIMERS_MODE = "extra_timers_mode"
    }
}
