import Foundation
import Network

class NetworkBridgeService {
    private var listener: NWListener?
    private var connection: NWConnection?
    private var buffer = Data()

    var onStatusReceived: ((WatchStatus) -> Void)?
    var onConnectionStateChanged: ((ConnectionState) -> Void)?

    func startListening() {
        do {
            let parameters = NWParameters.tcp
            let options = NWProtocolTCP.Options()
            options.enableKeepalive = true
            options.keepaliveInterval = 30

            listener = try NWListener(using: parameters, on: 9876)

            // Advertise via Bonjour
            listener?.service = NWListener.Service(name: "PixelWatchBridge", type: "_pwbridge._tcp")

            listener?.stateUpdateHandler = { [weak self] state in
                switch state {
                case .ready:
                    self?.onConnectionStateChanged?(.listening)
                case .failed(let error):
                    print("Listener failed: \(error)")
                    self?.onConnectionStateChanged?(.disconnected)
                case .cancelled:
                    self?.onConnectionStateChanged?(.disconnected)
                default:
                    break
                }
            }

            listener?.newConnectionHandler = { [weak self] connection in
                self?.handleNewConnection(connection)
            }

            listener?.start(queue: .global(qos: .userInitiated))
        } catch {
            print("Failed to create listener: \(error)")
            onConnectionStateChanged?(.disconnected)
        }
    }

    func stopListening() {
        connection?.cancel()
        connection = nil
        listener?.cancel()
        listener = nil
        onConnectionStateChanged?(.disconnected)
    }

    private func handleNewConnection(_ newConnection: NWConnection) {
        // Close existing connection if any
        connection?.cancel()
        connection = newConnection

        connection?.stateUpdateHandler = { [weak self] state in
            switch state {
            case .ready:
                let endpoint = newConnection.endpoint
                let name: String
                switch endpoint {
                case .hostPort(let host, _):
                    name = "\(host)"
                default:
                    name = "Android Device"
                }
                self?.onConnectionStateChanged?(.connected(peerName: name))
                self?.startReceiving()
            case .failed(let error):
                print("Connection failed: \(error)")
                self?.onConnectionStateChanged?(.disconnected)
                self?.connection = nil
            case .cancelled:
                self?.onConnectionStateChanged?(.disconnected)
                self?.connection = nil
            default:
                break
            }
        }

        connection?.start(queue: .global(qos: .userInitiated))
    }

    private func startReceiving() {
        connection?.receive(minimumIncompleteLength: 1, maximumLength: 65536) { [weak self] content, _, isComplete, error in
            if let data = content {
                self?.buffer.append(data)
                self?.processBuffer()
            }

            if isComplete {
                self?.onConnectionStateChanged?(.disconnected)
                self?.connection = nil
                return
            }

            if error == nil {
                self?.startReceiving()
            }
        }
    }

    private func processBuffer() {
        // Newline-delimited JSON
        while let newlineIndex = buffer.firstIndex(of: UInt8(ascii: "\n")) {
            let lineData = buffer[buffer.startIndex..<newlineIndex]
            buffer = Data(buffer[buffer.index(after: newlineIndex)...])

            guard let command = WorkoutCommand.fromJson(Data(lineData)) else { continue }

            switch command.command {
            case .PING:
                sendCommand(WorkoutCommand.pong(replyTo: command.id))
            case .STATUS_UPDATE:
                if let status = WatchStatus.from(command: command) {
                    onStatusReceived?(status)
                }
            case .ACK:
                break // Acknowledged
            default:
                break
            }
        }
    }

    func sendCommand(_ command: WorkoutCommand) {
        guard let jsonString = command.toJsonString() else { return }
        let message = jsonString + "\n"
        guard let data = message.data(using: .utf8) else { return }

        connection?.send(content: data, completion: .contentProcessed { error in
            if let error = error {
                print("Send error: \(error)")
            }
        })
    }
}
