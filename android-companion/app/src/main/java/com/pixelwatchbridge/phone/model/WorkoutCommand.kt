package com.pixelwatchbridge.phone.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class WorkoutCommand(
    val version: Int = 1,
    val id: String,
    val timestamp: String,
    val command: CommandType,
    val workoutType: String? = null,
    val metadata: Map<String, String> = emptyMap()
) {
    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun fromJson(jsonString: String): WorkoutCommand = json.decodeFromString(jsonString)
    }

    fun toJson(): String = json.encodeToString(this)
}

@Serializable
enum class CommandType {
    START_WORKOUT,
    PAUSE_WORKOUT,
    RESUME_WORKOUT,
    STOP_WORKOUT,
    ACK,
    STATUS_UPDATE,
    PING,
    PONG,
    ERROR
}
