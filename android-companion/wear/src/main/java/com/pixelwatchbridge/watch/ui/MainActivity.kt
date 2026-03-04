package com.pixelwatchbridge.watch.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.pixelwatchbridge.watch.model.WorkoutTypeMapper
import com.pixelwatchbridge.watch.service.ExerciseService

class MainActivity : ComponentActivity() {

    private val requiredPermissions = arrayOf(
        Manifest.permission.BODY_SENSORS,
        Manifest.permission.ACTIVITY_RECOGNITION,
        Manifest.permission.ACCESS_FINE_LOCATION
    )

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* permissions granted or denied */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestMissingPermissions()
        setContent {
            WatchDashboard()
        }
    }

    private fun requestMissingPermissions() {
        val missing = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }
}

@Composable
fun WatchDashboard() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var service by remember { mutableStateOf<ExerciseService?>(null) }

    val connection = remember {
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                service = (binder as ExerciseService.LocalBinder).getService()
            }
            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
            }
        }
    }

    DisposableEffect(Unit) {
        val intent = Intent(context, ExerciseService::class.java)
        context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        onDispose {
            context.unbindService(connection)
        }
    }

    MaterialTheme {
        Scaffold(
            timeText = { TimeText() }
        ) {
            if (service != null) {
                val isActive by service!!.isExerciseActive.collectAsState()
                val metrics by service!!.metrics.collectAsState()

                if (isActive) {
                    ActiveWorkoutScreen(metrics)
                } else {
                    IdleScreen()
                }
            } else {
                IdleScreen()
            }
        }
    }
}

@Composable
private fun IdleScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "PW Bridge",
            style = MaterialTheme.typography.title2
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Waiting for\nworkout command...",
            style = MaterialTheme.typography.body2,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ActiveWorkoutScreen(metrics: ExerciseService.ExerciseMetrics) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Workout type
        val displayName = metrics.workoutType?.let { WorkoutTypeMapper.displayName(it) } ?: "Workout"
        Text(
            text = displayName,
            style = MaterialTheme.typography.title3,
            color = Color(0xFF4CAF50)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Heart rate
        val hr = metrics.heartRate?.toInt()?.toString() ?: "--"
        Text(
            text = "$hr bpm",
            style = MaterialTheme.typography.display2,
            color = Color(0xFFFF5252)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Duration + Calories
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val duration = metrics.duration?.let {
                val mins = it.toMinutes()
                val secs = it.seconds % 60
                String.format("%d:%02d", mins, secs)
            } ?: "--:--"
            Text(text = duration, style = MaterialTheme.typography.body1)

            val cals = metrics.calories?.toInt()?.toString() ?: "--"
            Text(text = "$cals cal", style = MaterialTheme.typography.body1)
        }

        Spacer(modifier = Modifier.height(4.dp))

        // State
        val state = metrics.state?.name ?: ""
        if (state.isNotEmpty()) {
            Text(
                text = state,
                style = MaterialTheme.typography.caption3,
                color = MaterialTheme.colors.onSurfaceVariant
            )
        }
    }
}
