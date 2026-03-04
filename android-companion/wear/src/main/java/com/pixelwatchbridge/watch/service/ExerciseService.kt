package com.pixelwatchbridge.watch.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.util.Log
import androidx.health.services.client.ExerciseClient
import androidx.health.services.client.ExerciseUpdateCallback
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseConfig
import androidx.health.services.client.data.ExerciseLapSummary
import androidx.health.services.client.data.ExerciseState
import androidx.health.services.client.data.ExerciseType
import androidx.health.services.client.data.ExerciseUpdate
import androidx.health.services.client.data.WarmUpConfig
import androidx.health.services.client.endExercise
import androidx.health.services.client.getCapabilities
import androidx.health.services.client.pauseExercise
import androidx.health.services.client.resumeExercise
import androidx.health.services.client.startExercise
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.pixelwatchbridge.watch.model.WorkoutTypeMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ExerciseService : LifecycleService() {

    companion object {
        private const val TAG = "ExerciseService"
        private const val CHANNEL_ID = "exercise_channel"
        private const val NOTIFICATION_ID = 1
    }

    data class ExerciseMetrics(
        val heartRate: Double? = null,
        val calories: Double? = null,
        val duration: java.time.Duration? = null,
        val state: ExerciseState? = null,
        val workoutType: String? = null
    )

    inner class LocalBinder : Binder() {
        fun getService(): ExerciseService = this@ExerciseService
    }

    private val binder = LocalBinder()
    private lateinit var exerciseClient: ExerciseClient

    private val _metrics = MutableStateFlow(ExerciseMetrics())
    val metrics: StateFlow<ExerciseMetrics> = _metrics.asStateFlow()

    private val _isExerciseActive = MutableStateFlow(false)
    val isExerciseActive: StateFlow<Boolean> = _isExerciseActive.asStateFlow()

    private var currentWorkoutType: String? = null

    var onMetricsUpdated: ((ExerciseMetrics) -> Unit)? = null

    private val exerciseUpdateCallback = object : ExerciseUpdateCallback {
        override fun onExerciseUpdateReceived(update: ExerciseUpdate) {
            val latestMetrics = update.latestMetrics

            val heartRate = latestMetrics.getData(DataType.HEART_RATE_BPM)
                .lastOrNull()?.value

            val calories = latestMetrics.getData(DataType.CALORIES_TOTAL)
                .lastOrNull()?.value

            val duration = update.activeDurationCheckpoint?.activeDuration

            val state = update.exerciseStateInfo.state

            val newMetrics = ExerciseMetrics(
                heartRate = heartRate,
                calories = calories,
                duration = duration,
                state = state,
                workoutType = currentWorkoutType
            )

            _metrics.value = newMetrics
            _isExerciseActive.value = state == ExerciseState.ACTIVE ||
                    state == ExerciseState.USER_PAUSED ||
                    state == ExerciseState.AUTO_PAUSED

            onMetricsUpdated?.invoke(newMetrics)
        }

        override fun onLapSummaryReceived(lapSummary: ExerciseLapSummary) {
            Log.d(TAG, "Lap summary received")
        }

        override fun onRegistered() {
            Log.d(TAG, "Exercise update callback registered")
        }

        override fun onRegistrationFailed(throwable: Throwable) {
            Log.e(TAG, "Exercise update callback registration failed", throwable)
        }

        override fun onAvailabilityChanged(dataType: DataType<*, *>, availability: Availability) {
            Log.d(TAG, "Availability changed for $dataType: $availability")
        }
    }

    override fun onCreate() {
        super.onCreate()
        exerciseClient = HealthServices.getClient(this).exerciseClient
        createNotificationChannel()
    }

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }

    fun startWorkout(bridgeWorkoutType: String) {
        currentWorkoutType = bridgeWorkoutType
        lifecycleScope.launch {
            try {
                val exerciseType = WorkoutTypeMapper.toExerciseType(bridgeWorkoutType)
                val resolvedType = resolveExerciseType(exerciseType)

                val capabilities = exerciseClient.getCapabilities()
                val exerciseCapabilities = capabilities.getExerciseTypeCapabilities(resolvedType)

                val dataTypes = mutableSetOf<DataType<*, *>>()
                if (DataType.HEART_RATE_BPM in exerciseCapabilities.supportedDataTypes) {
                    dataTypes.add(DataType.HEART_RATE_BPM)
                }
                if (DataType.CALORIES_TOTAL in exerciseCapabilities.supportedDataTypes) {
                    dataTypes.add(DataType.CALORIES_TOTAL)
                }

                val config = ExerciseConfig(
                    exerciseType = resolvedType,
                    dataTypes = dataTypes,
                    isAutoPauseAndResumeEnabled = false,
                    isGpsEnabled = resolvedType in setOf(
                        ExerciseType.RUNNING,
                        ExerciseType.WALKING,
                        ExerciseType.HIKING,
                        ExerciseType.BIKING
                    )
                )

                exerciseClient.setUpdateCallback(exerciseUpdateCallback)
                exerciseClient.startExercise(config)

                _isExerciseActive.value = true
                startForeground(NOTIFICATION_ID, buildNotification(bridgeWorkoutType))

                Log.i(TAG, "Started workout: $bridgeWorkoutType -> $resolvedType")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start workout", e)
                _isExerciseActive.value = false
            }
        }
    }

    fun pauseWorkout() {
        lifecycleScope.launch {
            try {
                exerciseClient.pauseExercise()
                Log.i(TAG, "Workout paused")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to pause workout", e)
            }
        }
    }

    fun resumeWorkout() {
        lifecycleScope.launch {
            try {
                exerciseClient.resumeExercise()
                Log.i(TAG, "Workout resumed")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to resume workout", e)
            }
        }
    }

    fun stopWorkout() {
        lifecycleScope.launch {
            try {
                exerciseClient.endExercise()
                _isExerciseActive.value = false
                currentWorkoutType = null
                _metrics.value = ExerciseMetrics()
                stopForeground(STOP_FOREGROUND_REMOVE)
                Log.i(TAG, "Workout stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to stop workout", e)
            }
        }
    }

    private suspend fun resolveExerciseType(requested: ExerciseType): ExerciseType {
        return try {
            val capabilities = exerciseClient.getCapabilities()
            if (requested in capabilities.supportedExerciseTypes) {
                requested
            } else {
                Log.w(TAG, "$requested not supported, falling back to WORKOUT")
                ExerciseType.WORKOUT
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check capabilities", e)
            ExerciseType.WORKOUT
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Active Workout",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows when a workout is active"
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(workoutType: String): Notification {
        val displayName = WorkoutTypeMapper.displayName(workoutType)
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Workout Active")
            .setContentText(displayName)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        exerciseClient.clearUpdateCallbackAsync(exerciseUpdateCallback)
    }
}
