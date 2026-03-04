import SwiftUI

@main
struct PixelWatchBridgeApp: App {
    @StateObject private var bridgeManager = BridgeManager()

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(bridgeManager)
                .onOpenURL { url in
                    bridgeManager.handleURL(url)
                }
        }
    }
}
