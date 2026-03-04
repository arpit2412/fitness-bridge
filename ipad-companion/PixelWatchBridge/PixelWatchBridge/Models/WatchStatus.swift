import Foundation

struct WatchStatus {
    let heartRate: Double?
    let calories: Double?
    let duration: TimeInterval?
    let workoutState: String?

    var formattedHeartRate: String {
        guard let hr = heartRate else { return "--" }
        return "\(Int(hr)) bpm"
    }

    var formattedCalories: String {
        guard let cal = calories else { return "--" }
        return "\(Int(cal)) kcal"
    }

    var formattedDuration: String {
        guard let dur = duration else { return "--:--" }
        let minutes = Int(dur) / 60
        let seconds = Int(dur) % 60
        return String(format: "%d:%02d", minutes, seconds)
    }

    static func from(command: WorkoutCommand) -> WatchStatus? {
        guard command.command == .STATUS_UPDATE else { return nil }
        return WatchStatus(
            heartRate: command.metadata["heartRate"].flatMap(Double.init),
            calories: command.metadata["calories"].flatMap(Double.init),
            duration: command.metadata["duration"].flatMap(Double.init),
            workoutState: command.metadata["state"]
        )
    }
}
