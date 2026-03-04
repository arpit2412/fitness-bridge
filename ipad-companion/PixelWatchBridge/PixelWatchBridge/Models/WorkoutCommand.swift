import Foundation

struct WorkoutCommand: Codable {
    let version: Int
    let id: String
    let timestamp: String
    let command: CommandType
    let workoutType: String?
    let metadata: [String: String]

    enum CommandType: String, Codable {
        case START_WORKOUT
        case PAUSE_WORKOUT
        case RESUME_WORKOUT
        case STOP_WORKOUT
        case ACK
        case STATUS_UPDATE
        case PING
        case PONG
        case ERROR
    }

    static func start(workoutType: WorkoutType) -> WorkoutCommand {
        WorkoutCommand(
            version: 1,
            id: UUID().uuidString,
            timestamp: ISO8601DateFormatter().string(from: Date()),
            command: .START_WORKOUT,
            workoutType: workoutType.bridgeType,
            metadata: ["source": "apple_fitness"]
        )
    }

    static func pause() -> WorkoutCommand {
        WorkoutCommand(
            version: 1,
            id: UUID().uuidString,
            timestamp: ISO8601DateFormatter().string(from: Date()),
            command: .PAUSE_WORKOUT,
            workoutType: nil,
            metadata: [:]
        )
    }

    static func resume() -> WorkoutCommand {
        WorkoutCommand(
            version: 1,
            id: UUID().uuidString,
            timestamp: ISO8601DateFormatter().string(from: Date()),
            command: .RESUME_WORKOUT,
            workoutType: nil,
            metadata: [:]
        )
    }

    static func stop() -> WorkoutCommand {
        WorkoutCommand(
            version: 1,
            id: UUID().uuidString,
            timestamp: ISO8601DateFormatter().string(from: Date()),
            command: .STOP_WORKOUT,
            workoutType: nil,
            metadata: [:]
        )
    }

    static func ping() -> WorkoutCommand {
        WorkoutCommand(
            version: 1,
            id: UUID().uuidString,
            timestamp: ISO8601DateFormatter().string(from: Date()),
            command: .PING,
            workoutType: nil,
            metadata: [:]
        )
    }

    static func pong(replyTo: String) -> WorkoutCommand {
        WorkoutCommand(
            version: 1,
            id: UUID().uuidString,
            timestamp: ISO8601DateFormatter().string(from: Date()),
            command: .PONG,
            workoutType: nil,
            metadata: ["replyTo": replyTo]
        )
    }

    func toJsonData() -> Data? {
        try? JSONEncoder().encode(self)
    }

    func toJsonString() -> String? {
        guard let data = toJsonData() else { return nil }
        return String(data: data, encoding: .utf8)
    }

    static func fromJson(_ data: Data) -> WorkoutCommand? {
        try? JSONDecoder().decode(WorkoutCommand.self, from: data)
    }

    static func fromJsonString(_ string: String) -> WorkoutCommand? {
        guard let data = string.data(using: .utf8) else { return nil }
        return fromJson(data)
    }
}
