package com.pixelwatchbridge.phone.service

import android.util.Log
import com.pixelwatchbridge.phone.model.CommandType
import com.pixelwatchbridge.phone.model.WorkoutCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.time.Instant
import java.util.UUID

class TcpClientService {

    companion object {
        private const val TAG = "TcpClient"
        private const val CONNECT_TIMEOUT_MS = 5000
        private const val PING_INTERVAL_MS = 30_000L
        private const val RECONNECT_DELAY_MS = 5_000L
        private const val MAX_RECONNECT_ATTEMPTS = 10
    }

    enum class ConnectionState {
        DISCONNECTED, CONNECTING, CONNECTED
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var socket: Socket? = null
    private var writer: PrintWriter? = null
    private var readJob: Job? = null
    private var pingJob: Job? = null
    private var reconnectAttempts = 0

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    var onCommandReceived: ((WorkoutCommand) -> Unit)? = null
    var onDisconnected: (() -> Unit)? = null

    private var targetHost: String? = null
    private var targetPort: Int? = null

    fun connect(host: String, port: Int) {
        targetHost = host
        targetPort = port
        reconnectAttempts = 0
        doConnect(host, port)
    }

    private fun doConnect(host: String, port: Int) {
        if (_connectionState.value == ConnectionState.CONNECTING) return

        _connectionState.value = ConnectionState.CONNECTING

        scope.launch {
            try {
                val sock = Socket()
                sock.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
                sock.keepAlive = true

                socket = sock
                writer = PrintWriter(sock.getOutputStream(), true)

                _connectionState.value = ConnectionState.CONNECTED
                reconnectAttempts = 0
                Log.i(TAG, "Connected to $host:$port")

                startReading(sock)
                startPinging()
            } catch (e: Exception) {
                Log.e(TAG, "Connection failed to $host:$port", e)
                _connectionState.value = ConnectionState.DISCONNECTED
                attemptReconnect()
            }
        }
    }

    fun disconnect() {
        targetHost = null
        targetPort = null
        reconnectAttempts = MAX_RECONNECT_ATTEMPTS // prevent reconnect
        cleanup()
    }

    fun destroy() {
        disconnect()
        scope.cancel()
    }

    private fun cleanup() {
        pingJob?.cancel()
        readJob?.cancel()
        try { writer?.close() } catch (_: Exception) {}
        try { socket?.close() } catch (_: Exception) {}
        writer = null
        socket = null
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    fun sendCommand(command: WorkoutCommand) {
        scope.launch {
            try {
                val json = command.toJson()
                writer?.println(json)
                writer?.flush()
                Log.d(TAG, "Sent: ${command.command}")
            } catch (e: Exception) {
                Log.e(TAG, "Send failed", e)
                handleDisconnect()
            }
        }
    }

    private fun startReading(sock: Socket) {
        readJob = scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                while (isActive && !sock.isClosed) {
                    val line = reader.readLine() ?: break
                    processLine(line)
                }
            } catch (e: Exception) {
                if (isActive) {
                    Log.e(TAG, "Read error", e)
                }
            } finally {
                handleDisconnect()
            }
        }
    }

    private fun processLine(line: String) {
        try {
            val command = WorkoutCommand.fromJson(line)

            when (command.command) {
                CommandType.PING -> {
                    val pong = WorkoutCommand(
                        version = 1,
                        id = UUID.randomUUID().toString(),
                        timestamp = Instant.now().toString(),
                        command = CommandType.PONG,
                        metadata = mapOf("replyTo" to command.id)
                    )
                    sendCommand(pong)
                }
                else -> onCommandReceived?.invoke(command)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse line: $line", e)
        }
    }

    private fun startPinging() {
        pingJob = scope.launch {
            while (isActive && _connectionState.value == ConnectionState.CONNECTED) {
                delay(PING_INTERVAL_MS)
                val ping = WorkoutCommand(
                    version = 1,
                    id = UUID.randomUUID().toString(),
                    timestamp = Instant.now().toString(),
                    command = CommandType.PING
                )
                sendCommand(ping)
            }
        }
    }

    private fun handleDisconnect() {
        cleanup()
        onDisconnected?.invoke()
        attemptReconnect()
    }

    private fun attemptReconnect() {
        val host = targetHost ?: return
        val port = targetPort ?: return

        if (reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
            Log.w(TAG, "Max reconnect attempts reached")
            return
        }

        reconnectAttempts++
        scope.launch {
            val delayMs = RECONNECT_DELAY_MS * reconnectAttempts.coerceAtMost(5)
            Log.i(TAG, "Reconnecting in ${delayMs}ms (attempt $reconnectAttempts)")
            delay(delayMs)
            doConnect(host, port)
        }
    }
}
