import SwiftUI

struct ContentView: View {
    @EnvironmentObject var bridge: BridgeManager
    @State private var showWorkoutPicker = false

    var body: some View {
        NavigationStack {
            VStack(spacing: 24) {
                // Connection Status Card
                GroupBox {
                    HStack {
                        Circle()
                            .fill(statusColor)
                            .frame(width: 12, height: 12)
                        Text(bridge.connectionState.displayText)
                            .font(.headline)
                        Spacer()
                    }
                    .padding(.vertical, 4)
                } label: {
                    Label("Connection", systemImage: "wifi")
                }

                // Active Workout Card
                if let workout = bridge.activeWorkout {
                    GroupBox {
                        VStack(alignment: .leading, spacing: 12) {
                            HStack {
                                Text(workout.displayName)
                                    .font(.title2.bold())
                                Spacer()
                                Image(systemName: "figure.run")
                                    .font(.title2)
                                    .foregroundStyle(.green)
                            }

                            if let status = bridge.watchStatus {
                                Divider()
                                HStack(spacing: 24) {
                                    StatView(label: "Heart Rate", value: status.formattedHeartRate, icon: "heart.fill", color: .red)
                                    StatView(label: "Calories", value: status.formattedCalories, icon: "flame.fill", color: .orange)
                                    StatView(label: "Duration", value: status.formattedDuration, icon: "clock.fill", color: .blue)
                                }
                            }

                            HStack(spacing: 12) {
                                Button("Pause") { bridge.pauseWorkout() }
                                    .buttonStyle(.bordered)
                                Button("Resume") { bridge.resumeWorkout() }
                                    .buttonStyle(.bordered)
                                Spacer()
                                Button("Stop") { bridge.stopWorkout() }
                                    .buttonStyle(.borderedProminent)
                                    .tint(.red)
                            }
                        }
                        .padding(.vertical, 4)
                    } label: {
                        Label("Active Workout", systemImage: "figure.strengthtraining.traditional")
                    }
                }

                // Quick Start Buttons (Fitness+ favorites)
                GroupBox {
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 100))], spacing: 12) {
                        ForEach(WorkoutType.fitnessPlus) { type in
                            Button {
                                bridge.startWorkout(type)
                            } label: {
                                VStack {
                                    Image(systemName: iconForWorkout(type))
                                        .font(.title2)
                                    Text(type.displayName)
                                        .font(.caption)
                                }
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 8)
                            }
                            .buttonStyle(.bordered)
                            .disabled(bridge.activeWorkout != nil)
                        }
                    }
                    .padding(.vertical, 4)
                } label: {
                    Label("Quick Start", systemImage: "bolt.fill")
                }

                // More workout types
                Button("All Workout Types...") {
                    showWorkoutPicker = true
                }
                .disabled(bridge.activeWorkout != nil)

                Spacer()
            }
            .padding()
            .navigationTitle("PixelWatch Bridge")
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button(bridge.connectionState == .disconnected ? "Start Bridge" : "Stop Bridge") {
                        if bridge.connectionState == .disconnected {
                            bridge.startBridge()
                        } else {
                            bridge.stopBridge()
                        }
                    }
                }
            }
            .sheet(isPresented: $showWorkoutPicker) {
                ManualWorkoutView()
            }
            .onAppear {
                bridge.startBridge()
            }
        }
    }

    var statusColor: Color {
        switch bridge.connectionState {
        case .disconnected: return .red
        case .listening: return .yellow
        case .connected: return .green
        }
    }

    func iconForWorkout(_ type: WorkoutType) -> String {
        switch type {
        case .hiit: return "flame"
        case .yoga: return "figure.yoga"
        case .strengthTraditional: return "dumbbell"
        case .cycling: return "bicycle"
        case .rowing: return "oar.2.crossed"
        case .running: return "figure.run"
        case .walking: return "figure.walk"
        case .dance: return "figure.dance"
        case .pilates: return "figure.pilates"
        case .coreTraining: return "figure.core.training"
        case .meditation: return "brain.head.profile"
        case .cooldown: return "wind"
        case .kickboxing: return "figure.kickboxing"
        case .swimming: return "figure.pool.swim"
        default: return "figure.mixed.cardio"
        }
    }
}

struct StatView: View {
    let label: String
    let value: String
    let icon: String
    let color: Color

    var body: some View {
        VStack(spacing: 4) {
            Image(systemName: icon)
                .foregroundStyle(color)
            Text(value)
                .font(.title3.monospacedDigit())
            Text(label)
                .font(.caption2)
                .foregroundStyle(.secondary)
        }
    }
}
