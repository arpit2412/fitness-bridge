package com.pixelwatchbridge.watch.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.pixelwatchbridge.watch.model.CommandType
import com.pixelwatchbridge.watch.model.WorkoutCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.UUID

class CommandListenerService : WearableListenerService() {

    companion object {
        private const val TAG = "CommandListener"
        const val COMMAND_PATH = "/workout/command"
        const val STATUS_PATH = "/workout/status"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var exerciseService: ExerciseService? = null
    private var serviceBound = false

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            exerciseService = (binder as ExerciseService.LocalBinder).getService()
            serviceBound = true

            exerciseService?.onMetricsUpdated = { metrics ->
                sendStatusUpdate(metrics)
            }

            Log.d(TAG, "ExerciseService bound")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            exerciseService = null
            serviceBound = false
            Log.d(TAG, "ExerciseService unbound")
        }
    }

    override fun onCreate() {
        super.onCreate()
        bindExerciseService()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (serviceBound) {
            unbindService(serviceConnection)
            serviceBound = false
        }
        scope.cancel()
    }

    private fun bindExerciseService() {
        val intent = Intent(this, ExerciseService::class.java)
        startService(intent)
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path != COMMAND_PATH) return

        val payload = String(messageEvent.data, Charsets.UTF_8)
        Log.d(TAG, "Received command: $payload")

        val command = try {
            WorkoutCommand.fromJson(payload)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse command", e)
            sendAck(messageEvent.sourceNodeId, "unknown", success = false, error = "Parse error: ${e.message}")
            return
        }

        when (command.command) {
            CommandType.START_WORKOUT -> {
                val workoutType = command.workoutType
                if (workoutType == null) {
                    sendAck(messageEvent.sourceNodeId, command.id, success = false, error = "Missing workoutType")
                    return
                }
                exerciseService?.startWorkout(workoutType)
                sendAck(messageEvent.sourceNodeId, command.id, success = true)
            }

            CommandType.PAUSE_WORKOUT -> {
                exerciseService?.pauseWorkout()
                sendAck(messageEvent.sourceNodeId, command.id, success = true)
            }

            CommandType.RESUME_WORKOUT -> {
                exerciseService?.resumeWorkout()
                sendAck(messageEvent.sourceNodeId, command.id, success = true)
            }

            CommandType.STOP_WORKOUT -> {
                exerciseService?.stopWorkout()
                sendAck(messageEvent.sourceNodeId, command.id, success = true)
            }

            CommandType.PING -> {
                sendPong(messageEvent.sourceNodeId, command.id)
            }

            else -> {
                Log.w(TAG, "Unhandled command: ${command.command}")
            }
        }
    }

    private fun sendAck(nodeId: String, replyToId: String, success: Boolean, error: String? = null) {
        val metadata = mutableMapOf(
            "replyTo" to replyToId,
            "success" to success.toString()
        )
        if (error != null) {
            metadata["error"] = error
        }

        val ack = WorkoutCommand(
            version = 1,
            id = UUID.randomUUID().toString(),
            timestamp = Instant.now().toString(),
            command = CommandType.ACK,
            metadata = metadata
        )

        sendMessage(nodeId, STATUS_PATH, ack)
    }

    private fun sendPong(nodeId: String, replyToId: String) {
        val pong = WorkoutCommand(
            version = 1,
            id = UUID.randomUUID().toString(),
            timestamp = Instant.now().toString(),
            command = CommandType.PONG,
            metadata = mapOf("replyTo" to replyToId)
        )

        sendMessage(nodeId, STATUS_PATH, pong)
    }

    private fun sendStatusUpdate(metrics: ExerciseService.ExerciseMetrics) {
        val metadata = mutableMapOf<String, String>()
        metrics.heartRate?.let { metadata["heartRate"] = it.toString() }
        metrics.calories?.let { metadata["calories"] = it.toString() }
        metrics.duration?.let { metadata["duration"] = it.seconds.toString() }
        metrics.state?.let { metadata["state"] = it.name }
        metrics.workoutType?.let { metadata["workoutType"] = it }

        val status = WorkoutCommand(
            version = 1,
            id = UUID.randomUUID().toString(),
            timestamp = Instant.now().toString(),
            command = CommandType.STATUS_UPDATE,
            metadata = metadata
        )

        scope.launch {
            try {
                val nodes = Wearable.getNodeClient(this@CommandListenerService).connectedNodes.await()
                for (node in nodes) {
                    sendMessage(node.id, STATUS_PATH, status)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send status to connected nodes", e)
            }
        }
    }

    private fun sendMessage(nodeId: String, path: String, command: WorkoutCommand) {
        scope.launch {
            try {
                val data = command.toJson().toByteArray(Charsets.UTF_8)
                Wearable.getMessageClient(this@CommandListenerService)
                    .sendMessage(nodeId, path, data)
                    .await()
                Log.d(TAG, "Sent ${command.command} to $nodeId")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send message to $nodeId", e)
            }
        }
    }
}
