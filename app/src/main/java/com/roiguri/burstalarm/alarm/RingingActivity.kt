package com.roiguri.burstalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.roiguri.burstalarm.data.local.BurstDatabase
import com.roiguri.burstalarm.data.preferences.UserPreferencesRepository
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.model.AlarmInstance
import com.roiguri.burstalarm.model.TimeFormatMode
import com.roiguri.burstalarm.ui.alarms.RingingScreen
import com.roiguri.burstalarm.ui.theme.AppThemeMode
import com.roiguri.burstalarm.ui.theme.BurstAlarmTheme
import com.roiguri.burstalarm.ui.theme.resolveDarkTheme
import com.roiguri.burstalarm.ui.theme.resolveIs24Hour
import kotlinx.coroutines.flow.first
import java.util.Calendar

class RingingActivity : ComponentActivity() {

    private val closeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AlarmRingingService.ACTION_CLOSE_RINGING_UI) {
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        ContextCompat.registerReceiver(
            this,
            closeReceiver,
            IntentFilter(AlarmRingingService.ACTION_CLOSE_RINGING_UI),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val clusterId = intent.getLongExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, -1L)
        val instanceId = intent.getLongExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, -1L)
        val instanceIndex = intent.getIntExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, 0)
        val isSnooze = intent.getBooleanExtra(AlarmIntentExtras.EXTRA_IS_SNOOZE, false)

        setContent {
            var cluster by remember { mutableStateOf<AlarmCluster?>(null) }
            var showImUpButton by remember { mutableStateOf(false) }
            var themeMode by remember { mutableStateOf(AppThemeMode.SYSTEM) }
            var timeFormatMode by remember { mutableStateOf(TimeFormatMode.SYSTEM) }

            LaunchedEffect(clusterId) {
                val loaded = BurstDatabase.getInstance(applicationContext)
                    .alarmDao()
                    .getClusterById(clusterId)
                    ?.toDomain()
                val prefs = UserPreferencesRepository(applicationContext).preferencesFlow.first()
                showImUpButton = prefs.showImUpButton
                themeMode = prefs.themeMode
                timeFormatMode = prefs.timeFormatMode
                cluster = loaded ?: fallbackCluster()
            }

            val darkTheme = resolveDarkTheme(themeMode)
            val is24Hour = resolveIs24Hour(timeFormatMode, this)
            LaunchedEffect(darkTheme) {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            BurstAlarmTheme(darkTheme = darkTheme, is24Hour = is24Hour) {
                val activeCluster = cluster
                if (activeCluster != null) {
                    RingingScreen(
                        cluster = activeCluster,
                        currentInstanceIndex = instanceIndex.coerceIn(0, activeCluster.instances.lastIndex),
                        isSnooze = isSnooze,
                        showImUpButton = showImUpButton,
                        onImUpCancelRemaining = {
                            sendServiceAction(AlarmRingingService.ACTION_IM_UP, clusterId, instanceId, instanceIndex)
                            finish()
                        },
                        onSnooze = {
                            sendServiceAction(AlarmRingingService.ACTION_SNOOZE, clusterId, instanceId, instanceIndex)
                            finish()
                        },
                        onDismissCurrent = {
                            sendServiceAction(AlarmRingingService.ACTION_DISMISS, clusterId, instanceId, instanceIndex)
                            finish()
                        }
                    )
                }
            }
        }
    }

    private fun sendServiceAction(action: String, clusterId: Long, instanceId: Long, instanceIndex: Int) {
        val intent = Intent(this, AlarmRingingService::class.java).apply {
            this.action = action
            putExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, clusterId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, instanceId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, instanceIndex)
        }
        startService(intent)
    }

    private fun fallbackCluster(): AlarmCluster {
        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return AlarmCluster(
            id = -1L,
            startTimeMinutes = nowMin,
            intervalMinutes = 5,
            instances = listOf(AlarmInstance(id = -1L, minuteOfDay = nowMin))
        )
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(closeReceiver) }
        super.onDestroy()
    }
}
