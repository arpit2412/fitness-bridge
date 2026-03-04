package com.pixelwatchbridge.watch

import com.pixelwatchbridge.watch.model.WorkoutTypeMapper
import androidx.health.services.client.data.ExerciseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class WorkoutTypeMapperTest {

    @Test
    fun `common workout types map correctly`() {
        assertEquals(ExerciseType.RUNNING, WorkoutTypeMapper.toExerciseType("RUNNING"))
        assertEquals(ExerciseType.WALKING, WorkoutTypeMapper.toExerciseType("WALKING"))
        assertEquals(ExerciseType.BIKING, WorkoutTypeMapper.toExerciseType("CYCLING"))
        assertEquals(ExerciseType.YOGA, WorkoutTypeMapper.toExerciseType("YOGA"))
        assertEquals(ExerciseType.SWIMMING_POOL, WorkoutTypeMapper.toExerciseType("SWIMMING_POOL"))
        assertEquals(ExerciseType.HIKING, WorkoutTypeMapper.toExerciseType("HIKING"))
        assertEquals(ExerciseType.HIGH_INTENSITY_INTERVAL_TRAINING, WorkoutTypeMapper.toExerciseType("HIIT"))
        assertEquals(ExerciseType.STRENGTH_TRAINING, WorkoutTypeMapper.toExerciseType("STRENGTH_TRADITIONAL"))
        assertEquals(ExerciseType.DANCING, WorkoutTypeMapper.toExerciseType("DANCE"))
        assertEquals(ExerciseType.ROWING, WorkoutTypeMapper.toExerciseType("ROWING"))
    }

    @Test
    fun `unknown type falls back to WORKOUT`() {
        assertEquals(ExerciseType.WORKOUT, WorkoutTypeMapper.toExerciseType("UNKNOWN_TYPE"))
        assertEquals(ExerciseType.WORKOUT, WorkoutTypeMapper.toExerciseType(""))
        assertEquals(ExerciseType.WORKOUT, WorkoutTypeMapper.toExerciseType("IMAGINARY"))
    }

    @Test
    fun `all bridge types have mappings`() {
        val allTypes = WorkoutTypeMapper.allBridgeTypes()
        assert(allTypes.size >= 45) { "Expected at least 45 mappings, got ${allTypes.size}" }

        for (type in allTypes) {
            val exerciseType = WorkoutTypeMapper.toExerciseType(type)
            assertNotNull("$type should map to a non-null ExerciseType", exerciseType)
        }
    }

    @Test
    fun `display name formats correctly`() {
        assertEquals("Running", WorkoutTypeMapper.displayName("RUNNING"))
        assertEquals("Swimming pool", WorkoutTypeMapper.displayName("SWIMMING_POOL"))
        assertEquals("Hiit", WorkoutTypeMapper.displayName("HIIT"))
        assertEquals("Strength traditional", WorkoutTypeMapper.displayName("STRENGTH_TRADITIONAL"))
    }

    @Test
    fun `reverse mapping works`() {
        assertEquals("RUNNING", WorkoutTypeMapper.toBridgeType(ExerciseType.RUNNING))
        assertEquals("YOGA", WorkoutTypeMapper.toBridgeType(ExerciseType.YOGA))
        assertEquals("CYCLING", WorkoutTypeMapper.toBridgeType(ExerciseType.BIKING))
    }

    @Test
    fun `reverse mapping falls back to OTHER`() {
        assertEquals("OTHER", WorkoutTypeMapper.toBridgeType(ExerciseType.WORKOUT))
    }

    @Test
    fun `racquet sports map correctly`() {
        assertEquals(ExerciseType.TENNIS, WorkoutTypeMapper.toExerciseType("TENNIS"))
        assertEquals(ExerciseType.BADMINTON, WorkoutTypeMapper.toExerciseType("BADMINTON"))
        assertEquals(ExerciseType.SQUASH, WorkoutTypeMapper.toExerciseType("SQUASH"))
        assertEquals(ExerciseType.TABLE_TENNIS, WorkoutTypeMapper.toExerciseType("TABLE_TENNIS"))
    }

    @Test
    fun `team sports map correctly`() {
        assertEquals(ExerciseType.SOCCER, WorkoutTypeMapper.toExerciseType("SOCCER"))
        assertEquals(ExerciseType.BASKETBALL, WorkoutTypeMapper.toExerciseType("BASKETBALL"))
        assertEquals(ExerciseType.BASEBALL, WorkoutTypeMapper.toExerciseType("BASEBALL"))
        assertEquals(ExerciseType.VOLLEYBALL, WorkoutTypeMapper.toExerciseType("VOLLEYBALL"))
        assertEquals(ExerciseType.CRICKET, WorkoutTypeMapper.toExerciseType("CRICKET"))
    }

    @Test
    fun `outdoor sports map correctly`() {
        assertEquals(ExerciseType.ROCK_CLIMBING, WorkoutTypeMapper.toExerciseType("ROCK_CLIMBING"))
        assertEquals(ExerciseType.SKIING, WorkoutTypeMapper.toExerciseType("SKIING"))
        assertEquals(ExerciseType.SNOWBOARDING, WorkoutTypeMapper.toExerciseType("SNOWBOARDING"))
        assertEquals(ExerciseType.SURFING, WorkoutTypeMapper.toExerciseType("SURFING"))
    }
}
