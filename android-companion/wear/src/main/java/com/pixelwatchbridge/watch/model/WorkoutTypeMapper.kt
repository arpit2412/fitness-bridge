package com.pixelwatchbridge.watch.model

import androidx.health.services.client.data.ExerciseType

object WorkoutTypeMapper {

    private val bridgeToExercise: Map<String, ExerciseType> = mapOf(
        // Cardio
        "RUNNING" to ExerciseType.RUNNING,
        "WALKING" to ExerciseType.WALKING,
        "CYCLING" to ExerciseType.BIKING,
        "SWIMMING_POOL" to ExerciseType.SWIMMING_POOL,
        "SWIMMING_OPEN_WATER" to ExerciseType.SWIMMING_OPEN_WATER,
        "ELLIPTICAL" to ExerciseType.ELLIPTICAL,
        "ROWING" to ExerciseType.ROWING,
        "STAIR_CLIMBING" to ExerciseType.STAIR_CLIMBING,
        "JUMP_ROPE" to ExerciseType.JUMPING_JACK,

        // Strength & Conditioning
        "STRENGTH_TRADITIONAL" to ExerciseType.STRENGTH_TRAINING,
        "FUNCTIONAL_STRENGTH" to ExerciseType.STRENGTH_TRAINING,
        "CORE_TRAINING" to ExerciseType.CALISTHENICS,
        "HIIT" to ExerciseType.HIGH_INTENSITY_INTERVAL_TRAINING,
        "CROSS_TRAINING" to ExerciseType.EXERCISE_CLASS,

        // Mind & Body
        "YOGA" to ExerciseType.YOGA,
        "PILATES" to ExerciseType.PILATES,
        "MEDITATION" to ExerciseType.MEDITATION,
        "COOLDOWN" to ExerciseType.STRETCHING,

        // Dance & Fitness
        "DANCE" to ExerciseType.DANCING,
        "KICKBOXING" to ExerciseType.KICKBOXING,
        "BOXING" to ExerciseType.BOXING,
        "MARTIAL_ARTS" to ExerciseType.MARTIAL_ARTS,

        // Outdoor
        "HIKING" to ExerciseType.HIKING,
        "ROCK_CLIMBING" to ExerciseType.ROCK_CLIMBING,
        "SKIING" to ExerciseType.SKIING,
        "SNOWBOARDING" to ExerciseType.SNOWBOARDING,
        "SKATEBOARDING" to ExerciseType.SKATEBOARDING,
        "SURFING" to ExerciseType.SURFING,
        "PADDLE_SPORTS" to ExerciseType.PADDLING,

        // Racquet Sports
        "TENNIS" to ExerciseType.TENNIS,
        "BADMINTON" to ExerciseType.BADMINTON,
        "RACQUETBALL" to ExerciseType.RACQUETBALL,
        "SQUASH" to ExerciseType.SQUASH,
        "TABLE_TENNIS" to ExerciseType.TABLE_TENNIS,
        "PICKLEBALL" to ExerciseType.RACQUETBALL,

        // Team Sports
        "SOCCER" to ExerciseType.SOCCER,
        "BASKETBALL" to ExerciseType.BASKETBALL,
        "BASEBALL" to ExerciseType.BASEBALL,
        "VOLLEYBALL" to ExerciseType.VOLLEYBALL,
        "FOOTBALL" to ExerciseType.FOOTBALL_AMERICAN,
        "HOCKEY" to ExerciseType.ICE_HOCKEY,
        "RUGBY" to ExerciseType.RUGBY,
        "CRICKET" to ExerciseType.CRICKET,
        "LACROSSE" to ExerciseType.EXERCISE_CLASS,
        "HANDBALL" to ExerciseType.HANDBALL,

        // Water Sports
        "WATER_POLO" to ExerciseType.WATER_POLO,

        // Golf & Bowling
        "GOLF" to ExerciseType.GOLF,
        "BOWLING" to ExerciseType.EXERCISE_CLASS,

        // Other
        "WHEELCHAIR" to ExerciseType.WHEELCHAIR,
        "OTHER" to ExerciseType.WORKOUT,
    )

    private val exerciseToBridge: Map<ExerciseType, String> =
        bridgeToExercise.entries.associate { (k, v) -> v to k }

    fun toExerciseType(bridgeType: String): ExerciseType {
        return bridgeToExercise[bridgeType] ?: ExerciseType.WORKOUT
    }

    fun toBridgeType(exerciseType: ExerciseType): String {
        return exerciseToBridge[exerciseType] ?: "OTHER"
    }

    fun allBridgeTypes(): Set<String> = bridgeToExercise.keys

    fun displayName(bridgeType: String): String {
        return bridgeType
            .replace("_", " ")
            .lowercase()
            .replaceFirstChar { it.uppercase() }
    }
}
