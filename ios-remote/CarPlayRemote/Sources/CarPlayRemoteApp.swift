import SwiftUI

@main
struct CarPlayRemoteApp: App {
    @StateObject private var client = CarClient()

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(client)
        }
    }
}
