import SwiftUI

struct CarTabView: View {
    @EnvironmentObject var client: CarClient

    @State private var manualHostText: String = ""

    var body: some View {
        NavigationView {
            List {
                Section {
                    HStack(spacing: 12) {
                        VStack(alignment: .leading, spacing: 4) {
                            Text("TỐC ĐỘ XE")
                                .font(.caption.weight(.semibold))
                                .foregroundColor(.secondary)
                            HStack(alignment: .firstTextBaseline, spacing: 4) {
                                Text("\(client.status.speedKmh)")
                                    .font(.system(size: 40, weight: .bold, design: .rounded).monospacedDigit())
                                Text("km/h")
                                    .font(.subheadline.weight(.semibold))
                                    .foregroundColor(.secondary)
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding()
                        .background(Color(.tertiarySystemFill))
                        .cornerRadius(14)

                        VStack(alignment: .leading, spacing: 6) {
                            Text("ĐỊNH VỊ GPS")
                                .font(.caption.weight(.semibold))
                                .foregroundColor(.secondary)
                            Text(client.status.gpsLocked ? "Đã khóa vị trí" : "Đang dò GPS")
                                .font(.headline)
                                .foregroundColor(client.status.gpsLocked ? .green : .orange)
                            Text(client.status.routeActive ? "Đích: \(client.status.routeDest)" : "Chưa có lộ trình")
                                .font(.caption)
                                .foregroundColor(.secondary)
                                .lineLimit(1)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding()
                        .background(Color(.tertiarySystemFill))
                        .cornerRadius(14)
                    }
                    .listRowInsets(EdgeInsets(top: 12, leading: 14, bottom: 12, trailing: 14))
                }

                Section {
                    HStack {
                        Text("Âm lượng đầu xe")
                        Spacer()
                        Text("\(client.status.volume)%").foregroundColor(.blue).fontWeight(.semibold)
                    }
                    HStack(spacing: 12) {
                        Button {
                            Task { await client.sendControl("vol_down") }
                        } label: {
                            Label("Giảm âm", systemImage: "speaker.minus.fill")
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 10)
                                .background(Color(.tertiarySystemFill))
                                .cornerRadius(11)
                        }
                        Button {
                            Task { await client.sendControl("vol_up") }
                        } label: {
                            Label("Tăng âm", systemImage: "speaker.plus.fill")
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 10)
                                .background(Color(.tertiarySystemFill))
                                .cornerRadius(11)
                        }
                    }
                    .buttonStyle(.plain)

                    Toggle(isOn: Binding(
                        get: { client.status.bgAudio },
                        set: { _ in Task { await client.sendControl("bg_audio") } }
                    )) {
                        Label("Phát nhạc chạy nền", systemImage: "music.note")
                    }

                    Button {
                        Task { await client.sendControl("fullscreen") }
                    } label: {
                        Label("Phóng to / Thu nhỏ video", systemImage: "arrow.up.left.and.arrow.down.right")
                    }

                    Button {
                        Task { await client.sendControl("route_expand") }
                    } label: {
                        Label("Mở Bản đồ 3D trên xe", systemImage: "map.fill")
                    }
                } header: {
                    Text("Điều khiển màn hình xe")
                }

                Section {
                    HStack {
                        Circle()
                            .fill(client.isConnected ? Color.green : Color.orange)
                            .frame(width: 10, height: 10)
                        Text(client.statusMessage)
                            .font(.subheadline)
                    }

                    Button {
                        Task { await client.autoDiscoverCar() }
                    } label: {
                        HStack {
                            Label(client.isScanning ? "Đang dò đầu xe..." : "Tự dò tìm đầu xe (Offline)", systemImage: "dot.radiowaves.left.and.right")
                            Spacer()
                            if client.isScanning { ProgressView() }
                        }
                    }

                    if !client.discoveredHosts.isEmpty {
                        ForEach(client.discoveredHosts, id: \.self) { host in
                            Button {
                                client.connectManual(hostInput: host)
                            } label: {
                                HStack {
                                    Text(host.replacingOccurrences(of: "http://", with: ""))
                                    Spacer()
                                    if host == client.baseUrl && client.isConnected {
                                        Image(systemName: "checkmark").foregroundColor(.blue)
                                    }
                                }
                            }
                        }
                    }

                    HStack {
                        TextField("Nhập IP đầu xe (VD: 192.168.43.1:8080)", text: $manualHostText)
                            .keyboardType(.URL)
                            .autocapitalization(.none)
                            .disableAutocorrection(true)
                        Button("Nối") {
                            client.connectManual(hostInput: manualHostText)
                        }
                        .font(.body.weight(.semibold))
                    }
                } header: {
                    Text("Kết nối đầu xe (Không cần 4G / Internet)")
                } footer: {
                    Text("Để dùng khi không có mạng: bật Điểm phát Wi-Fi (Hotspot) trên đầu xe Android rồi bắt Wi-Fi đó trên iPhone, hoặc bật Điểm truy cập cá nhân trên iPhone để đầu xe nối vào.")
                }
            }
            .listStyle(.insetGrouped)
            .navigationTitle("Trên xe")
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    StatusPillBar(client: client)
                }
            }
            .onAppear {
                if manualHostText.isEmpty {
                    manualHostText = client.baseUrl.replacingOccurrences(of: "http://", with: "")
                }
            }
        }
        .navigationViewStyle(.stack)
    }
}
