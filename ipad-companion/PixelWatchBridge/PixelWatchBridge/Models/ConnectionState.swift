import Foundation

enum ConnectionState: Equatable {
    case disconnected
    case listening
    case connected(peerName: String)

    var displayText: String {
        switch self {
        case .disconnected: return "Disconnected"
        case .listening: return "Waiting for connection..."
        case .connected(let peer): return "Connected to \(peer)"
        }
    }

    var isConnected: Bool {
        if case .connected = self { return true }
        return false
    }
}
