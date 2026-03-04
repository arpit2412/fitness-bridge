package com.pixelwatchbridge.phone.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.util.Log
import com.pixelwatchbridge.phone.model.CommandType
import com.pixelwatchbridge.phone.model.WorkoutCommand
import com.pixelwatchbridge.phone.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class BridgeForegroundService : Service() {

    companion object {
        private const val TAG = "BridgeService"
        private const val CHANNEL_ID = "bridge_channel"
        private const val NOTIFICATION_ID = 100
    }

    data class BridgeState(
        val ipadConnected: Boolean = false,
        val watchConnected: Boolean = false,
        val isDiscovering: Boolean = false,
        val activeWorkout: String? = null,
        val lastStatus: WorkoutCommand? = null
    )

    inner class LocalBinder : Binder() {
        fun getService(): BridgeForegroundService = this@BridgeForegroundService
    }

    private val binder = LocalBinder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private lateinit var nsdDiscovery: NsdDiscoveryService
    private lateinit var tcpClient: TcpClientService
    private lateinit var watchMessage: WatchMessageService

    private val _bridgeState = MutableStateFlow(BridgeState())
    val bridgeState: StateFlow<BridgeState> = _bridgeState.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        nsdDiscovery = NsdDiscoveryService(this)
        tcpClient = TcpClientService()
        watchMessage = WatchMessageService(this)

        setupCallbacks()
        startForeground(NOTIFICATION_ID, buildNotification("Initializing..."))

        Log.i(TAG, "BridgeForegroundService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startBridge()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        super.onDestroy()
        stopBridge()
        scope.cancel()
    }

    private fun setupCallbacks() {
        // NSD -> TCP: when iPad is discovered, connect
        scope.launch {
            nsdDiscovery.discoveredService.collectLatest { service ->
                if (service != null) {
                    Log.i(TAG, "iPad discovered at ${service.host}:${service.port}")
                    tcpClient.connect(service.host, service.port)
                }
            }
        }

        // NSD discovery state
        scope.launch {
            nsdDiscovery.isDiscovering.collectLatest { discovering ->
                _bridgeState.value = _bridgeState.value.copy(isDiscovering = discovering)
            }
        }

        // TCP connection state
        scope.launch {
            tcpClient.connectionState.collectLatest { state ->
                val connected = state == TcpClientService.ConnectionState.CONNECTED
                _bridgeState.value = _bridgeState.value.copy(ipadConnected = connected)
                updateNotification()
            }
        }

        // TCP -> Watch: forward commands from iPad to watch
        tcpClient.onCommandReceived = { command ->
            Log.d(TAG, "Relaying to watch: ${command.command}")
            when (command.command) {
                CommandType.START_WORKOUT,
                CommandType.PAUSE_WORKOUT,
                CommandType.RESUME_WORKOUT,
                CommandType.STOP_WORKOUT -> {
                    watchMessage.sendCommandToWatch(command)
                    if (command.command == CommandType.START_WORKOUT) {
                        _bridgeState.value = _bridgeState.value.copy(activeWorkout = command.workoutType)
                    } else if (command.command == CommandType.STOP_WORKOUT) {
                        _bridgeState.value = _bridgeState.value.copy(activeWorkout = null, lastStatus = null)
                    }
                    updateNotification()
                }
                else -> {}
            }
        }

        tcpClient.onDisconnected = {
            _bridgeState.value = _bridgeState.value.copy(ipadConnected = false)
            updateNotification()
            // Re-start discovery when connection drops
            nsdDiscovery.startDiscovery()
        }

        // Watch -> TCP: forward status from watch to iPad
        watchMessage.onStatusReceived = { statusCommand ->
            Log.d(TAG, "Relaying to iPad: ${statusCommand.command}")
            _bridgeState.value = _bridgeState.value.copy(lastStatus = statusCommand)
            tcpClient.sendCommand(statusCommand)
        }

        // Watch connection state
        scope.launch {
            watchMessage.watchConnected.collectLatest { connected ->
                _bridgeState.value = _bridgeState.value.copy(watchConnected = connected)
                updateNotification()
            }
        }
    }

    private fun startBridge() {
        Log.i(TAG, "Starting bridge")
        watchMessage.start()
        nsdDiscovery.startDiscovery()
    }

    private fun stopBridge() {
        Log.i(TAG, "Stopping bridge")
        nsdDiscovery.stopDiscovery()
        tcpClient.disconnect()
        watchMessage.stop()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Bridge Status",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows the bridge connection status"
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(status: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("PixelWatch Bridge")
            .setContentText(status)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun updateNotification() {
        val state = _bridgeState.value
        val parts = mutableListOf<String>()

        if (state.ipadConnected) parts.add("iPad: Connected") else parts.add("iPad: Searching...")
        if (state.watchConnected) parts.add("Watch: Connected") else parts.add("Watch: --")
        state.activeWorkout?.let { parts.add("Workout: $it") }

        val status = parts.joinToString(" | ")
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(status))
    }
}
