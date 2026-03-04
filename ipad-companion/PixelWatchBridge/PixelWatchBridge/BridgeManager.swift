import Foundation
import Combine

@MainActor
class BridgeManager: ObservableObject {
    @Published var connectionState: ConnectionState = .disconnected
    @Published var activeWorkout: WorkoutType?
    @Published var watchStatus: WatchStatus?

    let networkService = NetworkBridgeService()
    let workoutDetection = WorkoutDetectionService()

    init() {
        setupBindings()
    }

    private func setupBindings() {
        networkService.onStatusReceived = { [weak self] status in
            Task { @MainActor in
                self?.watchStatus = status
            }
        }

        networkService.onConnectionStateChanged = { [weak self] state in
            Task { @MainActor in
                self?.connectionState = state
            }
        }

        workoutDetection.onWorkoutDetected = { [weak self] workoutType in
            self?.startWorkout(workoutType)
        }
    }

    func startBridge() {
        networkService.startListening()
    }

    func stopBridge() {
        networkService.stopListening()
    }

    func startWorkout(_ type: WorkoutType) {
        activeWorkout = type
        let command = WorkoutCommand.start(workoutType: type)
        networkService.sendCommand(command)
    }

    func pauseWorkout() {
        guard activeWorkout != nil else { return }
        networkService.sendCommand(WorkoutCommand.pause())
    }

    func resumeWorkout() {
        guard activeWorkout != nil else { return }
        networkService.sendCommand(WorkoutCommand.resume())
    }

    func stopWorkout() {
        activeWorkout = nil
        watchStatus = nil
        networkService.sendCommand(WorkoutCommand.stop())
    }

    func handleURL(_ url: URL) {
        guard url.scheme == "pixelwatchbridge" else { return }

        switch url.host {
        case "workout-detected":
            // Shortcuts automation detected a workout starting
            // Check query params for workout type hint
            if let components = URLComponents(url: url, resolvingAgainstBaseURL: false),
               let typeParam = components.queryItems?.first(where: { $0.name == "type" })?.value,
               let workoutType = WorkoutType(rawValue: typeParam) {
                startWorkout(workoutType)
            }
            // If no type specified, the UI will show the manual picker
        case "stop":
            stopWorkout()
        default:
            break
        }
    }
}
