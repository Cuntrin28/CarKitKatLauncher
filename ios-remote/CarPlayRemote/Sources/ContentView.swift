import SwiftUI

struct StatusPillBar: View {
    @ObservedObject var client: CarClient

    var body: some View {
        HStack(spacing: 6) {
            HStack(spacing: 4) {
                Circle()
                    .fill(client.isConnected ? Color.green : Color.orange)
                    .frame(width: 7, height: 7)
                Text("\(client.status.speedKmh) km/h")
                    .font(.caption.weight(.semibold).monospacedDigit())
            }
            .padding(.horizontal, 8)
            .padding(.vertical, 4)
            .background(Color(.tertiarySystemFill))
            .cornerRadius(999)

            Text(client.status.gpsLocked ? "GPS OK" : "GPS...")
                .font(.caption.weight(.semibold))
                .foregroundColor(client.status.gpsLocked ? .green : .orange)
                .padding(.horizontal, 8)
                .padding(.vertical, 4)
                .background(Color(.tertiarySystemFill))
                .cornerRadius(999)
        }
    }
}

struct ContentView: View {
    @EnvironmentObject var client: CarClient

    var body: some View {
        TabView {
            MusicTabView()
                .tabItem {
                    Image(systemName: "music.note")
                    Text("Nghe nhạc")
                }

            MapTabView()
                .tabItem {
                    Image(systemName: "location.fill")
                    Text("Bản đồ")
                }

            CarTabView()
                .tabItem {
                    Image(systemName: "car.fill")
                    Text("Trên xe")
                }
        }
        .tint(.blue)
    }
}
