package com.pixelwatchbridge.phone

import com.pixelwatchbridge.phone.model.CommandType
import com.pixelwatchbridge.phone.model.WorkoutCommand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutCommandTest {

    @Test
    fun `serialize and deserialize START_WORKOUT`() {
        val command = WorkoutCommand(
            version = 1,
            id = "test-id-123",
            timestamp = "2024-01-01T00:00:00Z",
            command = CommandType.START_WORKOUT,
            workoutType = "RUNNING",
            metadata = mapOf("source" to "apple_fitness")
        )

        val json = command.toJson()
        val parsed = WorkoutCommand.fromJson(json)

        assertEquals(1, parsed.version)
        assertEquals("test-id-123", parsed.id)
        assertEquals("2024-01-01T00:00:00Z", parsed.timestamp)
        assertEquals(CommandType.START_WORKOUT, parsed.command)
        assertEquals("RUNNING", parsed.workoutType)
        assertEquals("apple_fitness", parsed.metadata["source"])
    }

    @Test
    fun `serialize and deserialize STOP_WORKOUT without workoutType`() {
        val command = WorkoutCommand(
            version = 1,
            id = "stop-123",
            timestamp = "2024-01-01T00:01:00Z",
            command = CommandType.STOP_WORKOUT
        )

        val json = command.toJson()
        val parsed = WorkoutCommand.fromJson(json)

        assertEquals(CommandType.STOP_WORKOUT, parsed.command)
        assertNull(parsed.workoutType)
        assertEquals(emptyMap<String, String>(), parsed.metadata)
    }

    @Test
    fun `deserialize handles unknown keys gracefully`() {
        val json = """{"version":1,"id":"x","timestamp":"t","command":"PING","unknownField":"value"}"""
        val parsed = WorkoutCommand.fromJson(json)
        assertEquals(CommandType.PING, parsed.command)
    }

    @Test
    fun `STATUS_UPDATE with metrics`() {
        val command = WorkoutCommand(
            version = 1,
            id = "status-1",
            timestamp = "2024-01-01T00:05:00Z",
            command = CommandType.STATUS_UPDATE,
            metadata = mapOf(
                "heartRate" to "145.0",
                "calories" to "250.5",
                "duration" to "300",
                "state" to "ACTIVE"
            )
        )

        val json = command.toJson()
        val parsed = WorkoutCommand.fromJson(json)

        assertEquals(CommandType.STATUS_UPDATE, parsed.command)
        assertEquals("145.0", parsed.metadata["heartRate"])
        assertEquals("250.5", parsed.metadata["calories"])
        assertEquals("300", parsed.metadata["duration"])
        assertEquals("ACTIVE", parsed.metadata["state"])
    }

    @Test
    fun `all command types serialize correctly`() {
        for (type in CommandType.entries) {
            val command = WorkoutCommand(
                version = 1,
                id = "test-${type.name}",
                timestamp = "2024-01-01T00:00:00Z",
                command = type
            )
            val json = command.toJson()
            val parsed = WorkoutCommand.fromJson(json)
            assertEquals(type, parsed.command)
        }
    }

    @Test
    fun `json is single line (no newlines)`() {
        val command = WorkoutCommand(
            version = 1,
            id = "test",
            timestamp = "2024-01-01T00:00:00Z",
            command = CommandType.START_WORKOUT,
            workoutType = "YOGA",
            metadata = mapOf("key" to "value")
        )

        val json = command.toJson()
        assert(!json.contains("\n")) { "JSON should be single-line for newline-delimited protocol" }
    }

    @Test
    fun `ACK with replyTo`() {
        val command = WorkoutCommand(
            version = 1,
            id = "ack-1",
            timestamp = "2024-01-01T00:00:00Z",
            command = CommandType.ACK,
            metadata = mapOf("replyTo" to "original-id", "success" to "true")
        )

        val json = command.toJson()
        val parsed = WorkoutCommand.fromJson(json)

        assertEquals(CommandType.ACK, parsed.command)
        assertEquals("original-id", parsed.metadata["replyTo"])
        assertEquals("true", parsed.metadata["success"])
    }
}
