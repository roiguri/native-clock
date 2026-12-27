package com.roiguri.burstalarm.alarm

import android.app.Application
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

data class RingingUiState(
    val cluster: AlarmCluster? = null,
    val showImUpButton: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val timeFormatMode: TimeFormatMode = TimeFormatMode.SYSTEM
)

/**
 * Retains loaded ringing alarm state across configuration changes (e.g. rotation)
 * so the lock-screen UI never flashes blank waiting on Room/DataStore.
 */
class RingingViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(RingingUiState())
    val uiState: StateFlow<RingingUiState> = _uiState.asStateFlow()

    private var loadedClusterId: Long? = null

    fun ensureLoaded(clusterId: Long) {
        if (loadedClusterId == clusterId && _uiState.value.cluster != null) return
        loadedClusterId = clusterId
        val appContext = getApplication<Application>().applicationContext
        viewModelScope.launch {
            val loaded = BurstDatabase.getInstance(appContext)
                .alarmDao()
                .getClusterById(clusterId)
                ?.toDomain()
            val prefs = UserPreferencesRepository(appContext).preferencesFlow.first()
            _uiState.value = RingingUiState(
                cluster = loaded ?: fallbackCluster(),
                showImUpButton = prefs.showImUpButton,
                themeMode = prefs.themeMode,
                timeFormatMode = prefs.timeFormatMode
            )
        }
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
}

class RingingActivity : ComponentActivity() {

    private var receiverRegistered = false

    private val closeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AlarmRingingService.ACTION_CLOSE_RINGING_UI) {
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Never show a stale ringing screen if the alarm was already dismissed from outside the app.
        if (AlarmRingingService.activeRingingClusterId == null) {
            finish()
            return
        }

        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        ContextCompat.registerReceiver(
            this,
            closeReceiver,
            IntentFilter(AlarmRingingService.ACTION_CLOSE_RINGING_UI),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true

        val clusterId = intent.getLongExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, -1L)
        val instanceId = intent.getLongExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, -1L)
        val instanceIndex = intent.getIntExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, 0)
        val isSnooze = intent.getBooleanExtra(AlarmIntentExtras.EXTRA_IS_SNOOZE, false)

        setContent {
            val vm: RingingViewModel = viewModel()
            val uiState by vm.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(clusterId) {
                vm.ensureLoaded(clusterId)
            }

            val darkTheme = resolveDarkTheme(uiState.themeMode)
            val is24Hour = resolveIs24Hour(uiState.timeFormatMode, this)
            LaunchedEffect(darkTheme) {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            BurstAlarmTheme(darkTheme = darkTheme, is24Hour = is24Hour) {
                val activeCluster = uiState.cluster
                if (activeCluster != null) {
                    RingingScreen(
                        cluster = activeCluster,
                        currentInstanceIndex = instanceIndex.coerceIn(0, activeCluster.instances.lastIndex),
                        isSnooze = isSnooze,
                        showImUpButton = uiState.showImUpButton,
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

    override fun onResume() {
        super.onResume()
        if (AlarmRingingService.activeRingingClusterId == null) {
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
}
