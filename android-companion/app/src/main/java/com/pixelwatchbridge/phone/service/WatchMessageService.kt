package com.pixelwatchbridge.phone.service

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.pixelwatchbridge.phone.model.CommandType
import com.pixelwatchbridge.phone.model.WorkoutCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class WatchMessageService(private val context: Context) {

    companion object {
        private const val TAG = "WatchMessage"
        private const val COMMAND_PATH = "/workout/command"
        private const val STATUS_PATH = "/workout/status"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val messageClient: MessageClient by lazy {
        Wearable.getMessageClient(context)
    }

    private val _watchConnected = MutableStateFlow(false)
    val watchConnected: StateFlow<Boolean> = _watchConnected.asStateFlow()

    var onStatusReceived: ((WorkoutCommand) -> Unit)? = null

    private val messageListener = MessageClient.OnMessageReceivedListener { messageEvent ->
        handleMessage(messageEvent)
    }

    fun start() {
        messageClient.addListener(messageListener)
        checkWatchConnection()
        Log.i(TAG, "WatchMessageService started")
    }

    fun stop() {
        messageClient.removeListener(messageListener)
        scope.cancel()
        Log.i(TAG, "WatchMessageService stopped")
    }

    fun sendCommandToWatch(command: WorkoutCommand) {
        scope.launch {
            try {
                val nodes = Wearable.getNodeClient(context).connectedNodes.await()
                if (nodes.isEmpty()) {
                    Log.w(TAG, "No connected watch nodes")
                    _watchConnected.value = false
                    return@launch
                }

                val data = command.toJson().toByteArray(Charsets.UTF_8)

                for (node in nodes) {
                    try {
                        messageClient.sendMessage(node.id, COMMAND_PATH, data).await()
                        Log.d(TAG, "Sent ${command.command} to watch node ${node.displayName}")
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to send to node ${node.id}", e)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send command to watch", e)
            }
        }
    }

    private fun handleMessage(messageEvent: MessageEvent) {
        if (messageEvent.path != STATUS_PATH) return

        val payload = String(messageEvent.data, Charsets.UTF_8)
        Log.d(TAG, "Received from watch: $payload")

        try {
            val command = WorkoutCommand.fromJson(payload)
            onStatusReceived?.invoke(command)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse watch message", e)
        }
    }

    private fun checkWatchConnection() {
        scope.launch {
            try {
                val nodes = Wearable.getNodeClient(context).connectedNodes.await()
                _watchConnected.value = nodes.isNotEmpty()
                Log.i(TAG, "Watch connected: ${_watchConnected.value} (${nodes.size} nodes)")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to check watch connection", e)
                _watchConnected.value = false
            }
        }
    }
}
