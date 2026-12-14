import SwiftUI

struct MusicTabView: View {
    @EnvironmentObject var client: CarClient

    @State private var searchText: String = ""
    @State private var selectedSegment: Int = 0 // 0=Offline Trên xe, 1=Kết quả YT, 2=Đã nghe, 3=Đã tìm
    @State private var searchResults: [YtSearchItem] = []
    @State private var isSearching: Bool = false
    @State private var searchError: String?
    @State private var sliderVal: Double = 0
    @State private var isDraggingSeek: Bool = false

    private let presets: [(label: String, query: String)] = [
        ("V-Pop Mới", "nhac tre moi nhat 2026"),
        ("Remix TikTok", "nhac remix tiktok moi nhat"),
        ("Chill Lofi", "nhac chill lofi viet"),
        ("Bolero", "nhac bolero hay nhat")
    ]

    var body: some View {
        NavigationView {
            List {
                nowPlayingSection
                searchSection
                listSection
            }
            .listStyle(.insetGrouped)
            .navigationTitle("Nghe nhạc")
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    StatusPillBar(client: client)
                }
            }
            .onAppear {
                syncSliderFromStatus()
                Task {
                    await client.loadLocalMedia()
                    await client.loadYtHistory()
                }
            }
            .onReceive(client.$status) { _ in
                if !isDraggingSeek {
                    syncSliderFromStatus()
                }
            }
        }
        .navigationViewStyle(.stack)
    }

    private var nowPlayingSection: some View {
        Section {
            VStack(spacing: 14) {
                HStack(spacing: 12) {
                    RoundedRectangle(cornerRadius: 13, style: .continuous)
                        .fill(LinearGradient(colors: [Color(red: 0.98, green: 0.14, blue: 0.24), .purple],
                                             startPoint: .topLeading, endPoint: .bottomTrailing))
                        .frame(width: 54, height: 54)
                        .overlay(
                            Image(systemName: "music.note")
                                .font(.system(size: 24, weight: .semibold))
                                .foregroundColor(.white)
                        )
                        .shadow(color: Color.pink.opacity(0.32), radius: 8, y: 4)

                    VStack(alignment: .leading, spacing: 3) {
                        Text(client.status.title.isEmpty ? "CarPlay — Sẵn sàng" : client.status.title)
                            .font(.headline)
                            .lineLimit(2)
                        Text((client.status.playing ? "Đang phát trên đầu xe" : "Tạm dừng")
                             + (client.status.bgAudio ? " • Chạy nền" : ""))
                            .font(.subheadline)
                            .foregroundColor(.secondary)
                    }
                    Spacer(minLength: 0)
                }

                VStack(spacing: 4) {
                    Slider(
                        value: $sliderVal,
                        in: 0...max(1, client.status.durationMs),
                        onEditingChanged: { editing in
                            isDraggingSeek = editing
                            if !editing && client.status.durationMs > 0 {
                                Task { await client.sendControl("seek", positionMs: Int64(sliderVal)) }
                            }
                        }
                    )
                    .tint(.pink)
                    .disabled(client.status.durationMs <= 0)

                    HStack {
                        Text(formatMs(isDraggingSeek ? sliderVal : client.status.positionMs))
                        Spacer()
                        Text(formatMs(client.status.durationMs))
                    }
                    .font(.caption.monospacedDigit())
                    .foregroundColor(.secondary)
                }

                HStack(spacing: 24) {
                    Button { Task { await client.sendControl("prev") } } label: {
                        Image(systemName: "backward.end.fill").font(.title3)
                    }
                    Button { Task { await client.sendControl("rew") } } label: {
                        Image(systemName: "gobackward.15").font(.title2)
                    }
                    Button { Task { await client.sendControl("toggle") } } label: {
                        Image(systemName: client.status.playing ? "pause.circle.fill" : "play.circle.fill")
                            .font(.system(size: 54))
                            .foregroundColor(.primary)
                    }
                    Button { Task { await client.sendControl("fwd") } } label: {
                        Image(systemName: "goforward.15").font(.title2)
                    }
                    Button { Task { await client.sendControl("next") } } label: {
                        Image(systemName: "forward.end.fill").font(.title3)
                    }
                }
                .buttonStyle(.borderless)
                .foregroundColor(.primary)

                HStack(spacing: 8) {
                    Button {
                        Task { await client.sendControl("vol_down") }
                    } label: {
                        Label("Âm −", systemImage: "speaker.wave.1.fill")
                            .font(.caption.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 8)
                            .background(Color(.tertiarySystemFill))
                            .cornerRadius(10)
                    }
                    Button {
                        Task { await client.sendControl("vol_up") }
                    } label: {
                        Label("Âm + (\(client.status.volume)%)", systemImage: "speaker.wave.3.fill")
                            .font(.caption.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 8)
                            .background(Color(.tertiarySystemFill))
                            .cornerRadius(10)
                    }
                    Button {
                        Task { await client.sendControl("bg_audio") }
                    } label: {
                        Text(client.status.bgAudio ? "Nền: BẬT" : "Nền: TẮT")
                            .font(.caption.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 8)
                            .background(client.status.bgAudio ? Color.blue.opacity(0.18) : Color(.tertiarySystemFill))
                            .foregroundColor(client.status.bgAudio ? .blue : .primary)
                            .cornerRadius(10)
                    }
                }
                .buttonStyle(.plain)
            }
            .padding(.vertical, 4)
        }
    }

    private var searchSection: some View {
        Section {
            HStack(spacing: 8) {
                Image(systemName: "magnifyingglass").foregroundColor(.secondary)
                TextField("Tìm YouTube, lọc nhạc trên xe hoặc dán link...", text: $searchText)
                    .submitLabel(.search)
                    .onSubmit { runSearch(autoPlay: false) }
                if !searchText.isEmpty {
                    Button {
                        searchText = ""
                    } label: {
                        Image(systemName: "xmark.circle.fill").foregroundColor(.secondary)
                    }
                    .buttonStyle(.plain)
                }
                Button("Tìm") {
                    runSearch(autoPlay: false)
                }
                .font(.body.weight(.semibold))
                .foregroundColor(.blue)
                .buttonStyle(.plain)
            }

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(presets, id: \.query) { preset in
                        Button(preset.label) {
                            searchText = preset.query
                            runSearch(autoPlay: true)
                        }
                        .font(.subheadline.weight(.medium))
                        .padding(.horizontal, 12)
                        .padding(.vertical, 6)
                        .background(Color(.tertiarySystemFill))
                        .cornerRadius(16)
                    }
                    if !searchText.trimmingCharacters(in: .whitespaces).isEmpty {
                        Button("Phát thẳng link") {
                            let val = searchText.trimmingCharacters(in: .whitespaces)
                            Task { await client.playYouTube(input: val) }
                        }
                        .font(.subheadline.weight(.semibold))
                        .padding(.horizontal, 12)
                        .padding(.vertical, 6)
                        .background(Color.green.opacity(0.18))
                        .foregroundColor(.green)
                        .cornerRadius(16)
                    }
                }
                .buttonStyle(.plain)
            }
        }
    }

    private var listSection: some View {
        Section {
            Picker("Nguồn phát", selection: $selectedSegment) {
                Text("Trên xe (\(filteredLocalMedia.count))").tag(0)
                Text("YouTube (\(displayResults.count))").tag(1)
                Text("Đã nghe").tag(2)
                Text("Đã tìm").tag(3)
            }
            .pickerStyle(.segmented)

            if selectedSegment == 0 {
                if filteredLocalMedia.isEmpty {
                    emptyLabel("Không thấy nhạc/video offline trên xe hoặc đang chờ kết nối")
                } else {
                    ForEach(filteredLocalMedia) { item in
                        Button {
                            Task { await client.playLocal(item) }
                        } label: {
                            HStack(spacing: 12) {
                                RoundedRectangle(cornerRadius: 8, style: .continuous)
                                    .fill((item.isVideo == true) ? Color.indigo : Color.green)
                                    .frame(width: 34, height: 34)
                                    .overlay(
                                        Image(systemName: (item.isVideo == true) ? "film.fill" : "music.note")
                                            .font(.subheadline)
                                            .foregroundColor(.white)
                                    )
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(item.title)
                                        .font(.body)
                                        .foregroundColor(.primary)
                                        .lineLimit(2)
                                    Text("\(item.subtitle ?? "Tệp trên xe")\(item.duration?.isEmpty == false ? " • \(item.duration!)" : "")")
                                        .font(.caption)
                                        .foregroundColor(.secondary)
                                }
                                Spacer()
                                Image(systemName: "play.fill").font(.caption).foregroundColor(.secondary)
                            }
                        }
                    }
                }
            } else if selectedSegment == 1 {
                if isSearching {
                    HStack { ProgressView(); Text("Đang tìm trên YouTube...").foregroundColor(.secondary) }
                } else if let err = searchError {
                    Text(err).font(.subheadline).foregroundColor(.red)
                } else if displayResults.isEmpty {
                    emptyLabel("Nhập từ khóa để tìm YouTube (khi có mạng) hoặc chuyển tab Trên xe")
                } else {
                    ytListRows(displayResults)
                }
            } else if selectedSegment == 2 {
                let played = client.ytHistory.played ?? []
                if played.isEmpty {
                    emptyLabel("Chưa có lịch sử đã nghe")
                } else {
                    ytListRows(played)
                }
            } else {
                let keywords = client.ytHistory.searches ?? []
                if keywords.isEmpty {
                    emptyLabel("Chưa có từ khóa đã tìm")
                } else {
                    ForEach(keywords, id: \.self) { kw in
                        Button {
                            searchText = kw
                            runSearch(autoPlay: false)
                        } label: {
                            HStack {
                                Image(systemName: "clock").foregroundColor(.blue)
                                Text(kw).foregroundColor(.primary)
                                Spacer()
                                Image(systemName: "chevron.right").font(.caption).foregroundColor(.secondary)
                            }
                        }
                    }
                }
            }
        } header: {
            Text(selectedSegment == 0 ? "Nhạc & Video lưu trên xe (Offline)" : "Danh sách phát")
        }
    }

    private var filteredLocalMedia: [LocalMediaItem] {
        let q = OfflinePlaceStore.normalizeSearch(searchText)
        if q.isEmpty { return client.localMedia }
        return client.localMedia.filter {
            OfflinePlaceStore.normalizeSearch($0.title).contains(q)
                || OfflinePlaceStore.normalizeSearch($0.subtitle ?? "").contains(q)
        }
    }

    private var displayResults: [YtSearchItem] {
        searchResults.isEmpty ? (client.ytHistory.results ?? []) : searchResults
    }

    @ViewBuilder
    private func ytListRows(_ items: [YtSearchItem]) -> some View {
        ForEach(items) { item in
            Button {
                Task { await client.playYouTube(input: item.videoId, title: item.title) }
            } label: {
                HStack(spacing: 12) {
                    RoundedRectangle(cornerRadius: 8, style: .continuous)
                        .fill(LinearGradient(colors: [.pink, .purple], startPoint: .topLeading, endPoint: .bottomTrailing))
                        .frame(width: 34, height: 34)
                        .overlay(Image(systemName: "music.note").foregroundColor(.white).font(.subheadline))
                    VStack(alignment: .leading, spacing: 2) {
                        Text(item.title).foregroundColor(.primary).lineLimit(2)
                        Text("\(item.author ?? "YouTube")\(item.duration?.isEmpty == false ? " • \(item.duration!)" : "")")
                            .font(.caption)
                            .foregroundColor(.secondary)
                    }
                    Spacer()
                    Image(systemName: "chevron.right").font(.caption).foregroundColor(.secondary)
                }
            }
        }
    }

    private func emptyLabel(_ msg: String) -> some View {
        Text(msg).font(.subheadline).foregroundColor(.secondary).padding(.vertical, 8)
    }

    private func syncSliderFromStatus() {
        let dur = max(1, client.status.durationMs)
        sliderVal = min(dur, max(0, client.status.positionMs))
    }

    private func runSearch(autoPlay: Bool) {
        let q = searchText.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else { return }
        if q.lowercased().hasPrefix("http://") || q.lowercased().hasPrefix("https://") {
            Task { await client.playYouTube(input: q) }
            return
        }
        selectedSegment = 1
        isSearching = true
        searchError = nil
        Task {
            let res = await client.searchYouTube(q)
            isSearching = false
            searchResults = res.items
            searchError = res.error
            if autoPlay, let first = res.items.first {
                await client.playYouTube(input: first.videoId, title: first.title)
            }
        }
    }

    private func formatMs(_ ms: Double) -> String {
        let total = max(0, Int(ms / 1000.0))
        return String(format: "%02d:%02d", total / 60, total % 60)
    }
}
