package com.roiguri.burstalarm

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roiguri.burstalarm.ui.BurstApp
import com.roiguri.burstalarm.ui.BurstViewModel
import com.roiguri.burstalarm.ui.theme.BurstAlarmTheme
import com.roiguri.burstalarm.ui.theme.resolveDarkTheme
import com.roiguri.burstalarm.ui.theme.resolveIs24Hour

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                BurstApp(viewModel = vm)
            }
        }
    }
}
