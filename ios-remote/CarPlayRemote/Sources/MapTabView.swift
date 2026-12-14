import SwiftUI

struct MapTabView: View {
    @EnvironmentObject var client: CarClient

    @State private var originQuery: String = ""
    @State private var destQuery: String = ""
    @State private var viaQuery: String = ""
    @State private var showVia: Bool = false
    @State private var linkText: String = ""
    @State private var linkHint: String = "Apple / Google Maps / Tọa độ"
    @State private var assignSlot: String? = nil
    @State private var placeSuggestions: [PlaceResult] = []
    @State private var isRouting: Bool = false
    @State private var routeError: String? = nil

    var body: some View {
        NavigationView {
            List {
                routePlannerSection
                linkSection
                if client.status.routeActive || client.activeRouteResp != nil {
                    activeRouteSection
                }
                placesListSection
            }
            .listStyle(.insetGrouped)
            .navigationTitle("Bản đồ")
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    StatusPillBar(client: client)
                }
            }
            .onAppear {
                refreshDefaultPlaces()
                Task { await client.loadPresets() }
            }
        }
        .navigationViewStyle(.stack)
    }

    private var routePlannerSection: some View {
        Section {
            HStack(spacing: 10) {
                VStack(spacing: 4) {
                    Circle().fill(Color.blue).frame(width: 10, height: 10)
                    Rectangle().fill(Color.secondary.opacity(0.35)).frame(width: 2, height: 22)
                    RoundedRectangle(cornerRadius: 2).fill(Color.red).frame(width: 10, height: 10)
                }

                VStack(spacing: 0) {
                    TextField("Vị trí của bạn (GPS đầu xe)", text: $originQuery)
                        .frame(height: 38)
                    Divider()
                    HStack {
                        TextField("Chọn điểm đến (gõ không dấu)", text: $destQuery)
                            .frame(height: 38)
                            .submitLabel(.go)
                            .onSubmit { submitDestination() }
                            .onChange(of: destQuery) { newValue in
                                runPlaceAutocomplete(newValue)
                            }
                        if !destQuery.isEmpty {
                            Button {
                                destQuery = ""
                                refreshDefaultPlaces()
                            } label: {
                                Image(systemName: "xmark.circle.fill").foregroundColor(.secondary)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }

                Button {
                    let oldO = originQuery
                    originQuery = destQuery
                    destQuery = oldO
                    runPlaceAutocomplete(destQuery)
                } label: {
                    Image(systemName: "arrow.up.arrow.down.circle.fill")
                        .font(.title2)
                        .foregroundColor(.blue)
                }
                .buttonStyle(.plain)
            }

            if showVia {
                HStack {
                    Image(systemName: "point.topleft.down.curvedto.point.bottomright.up")
                        .foregroundColor(.secondary)
                    TextField("Điểm qua / Cầu / Đường", text: $viaQuery)
                    Button {
                        viaQuery = ""
                        showVia = false
                    } label: {
                        Image(systemName: "xmark.circle.fill").foregroundColor(.secondary)
                    }
                    .buttonStyle(.plain)
                }
            }

            HStack(spacing: 10) {
                favoriteSlotButton(
                    title: "Nhà riêng",
                    sub: client.homePreset?.name ?? "Đặt địa điểm",
                    icon: "house.fill",
                    color: .blue,
                    hasPlace: client.homePreset != nil,
                    onTap: { tapPreset("home", current: client.homePreset) },
                    onEdit: { startAssign("home") }
                )
                favoriteSlotButton(
                    title: "Cơ quan",
                    sub: client.workPreset?.name ?? "Đặt địa điểm",
                    icon: "briefcase.fill",
                    color: .orange,
                    hasPlace: client.workPreset != nil,
                    onTap: { tapPreset("work", current: client.workPreset) },
                    onEdit: { startAssign("work") }
                )
                favoriteSlotButton(
                    title: "Điểm qua",
                    sub: viaQuery.isEmpty ? "Thêm đường" : viaQuery,
                    icon: "plus",
                    color: .gray,
                    hasPlace: false,
                    onTap: { showVia.toggle() },
                    onEdit: {}
                )
            }
            .padding(.vertical, 2)

            Button {
                submitDestination()
            } label: {
                HStack {
                    Spacer()
                    if isRouting {
                        ProgressView().tint(.white)
                    } else {
                        Image(systemName: "location.fill")
                        Text("Chỉ đường lên xe").font(.headline)
                    }
                    Spacer()
                }
                .foregroundColor(.white)
                .padding(.vertical, 10)
                .background(Color.blue)
                .cornerRadius(12)
            }
            .buttonStyle(.plain)

            if let err = routeError {
                Text(err).font(.caption).foregroundColor(.red)
            }
        } header: {
            HStack {
                Text("Chỉ đường lên xe (Offline & Online)")
                Spacer()
                Button("Làm mới") {
                    assignSlot = nil
                    destQuery = ""
                    viaQuery = ""
                    routeError = nil
                    refreshDefaultPlaces()
                }
                .font(.caption.weight(.semibold))
                .textCase(nil)
            }
        }
    }

    private var linkSection: some View {
        Section {
            HStack {
                Image(systemName: "link").foregroundColor(.secondary)
                TextField("Dán link Maps hoặc tọa độ (21.58, 105.84)...", text: $linkText)
                    .submitLabel(.go)
                    .onSubmit { decodeLink(autoGo: false) }
                if !linkText.isEmpty {
                    Button {
                        linkText = ""
                        linkHint = "Apple / Google Maps / Tọa độ"
                    } label: {
                        Image(systemName: "xmark.circle.fill").foregroundColor(.secondary)
                    }
                    .buttonStyle(.plain)
                }
            }
            HStack(spacing: 10) {
                Button {
                    decodeLink(autoGo: false)
                } label: {
                    Text("Lấy điểm")
                        .font(.subheadline.weight(.semibold))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 9)
                        .background(Color(.tertiarySystemFill))
                        .foregroundColor(.blue)
                        .cornerRadius(10)
                }
                Button {
                    decodeLink(autoGo: true)
                } label: {
                    Text("Dẫn đường ngay")
                        .font(.subheadline.weight(.semibold))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 9)
                        .background(Color.green)
                        .foregroundColor(.white)
                        .cornerRadius(10)
                }
            }
            .buttonStyle(.plain)
        } header: {
            HStack {
                Text("Dán link Maps / Tọa độ")
                Spacer()
                Text(linkHint).font(.caption2).foregroundColor(.blue).textCase(nil)
            }
        }
    }

    private var activeRouteSection: some View {
        Section {
            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Text("Đích: \(client.activeRouteResp?.dest ?? client.status.routeDest)")
                        .font(.subheadline.weight(.semibold))
                        .foregroundColor(.secondary)
                    Spacer()
                    Text(client.activeRouteResp?.summary ?? client.status.routeSummary)
                        .font(.subheadline.weight(.bold))
                        .foregroundColor(.green)
                }
                let turnTitle = client.status.routeNextTurn.isEmpty
                    ? (client.activeRouteResp?.steps?.first?.text ?? "Đang dẫn đường")
                    : "\(client.status.routeNextTurn)\(client.status.routeNextDist.isEmpty ? "" : " • \(client.status.routeNextDist)")"
                Text(turnTitle)
                    .font(.title3.weight(.bold))
                    .foregroundColor(.blue)

                if let routes = client.activeRouteResp?.routes, routes.count > 1 {
                    ForEach(routes) { rt in
                        Button {
                            Task { await client.selectRoute(index: rt.index) }
                        } label: {
                            HStack {
                                Image(systemName: (rt.active == true) ? "checkmark.circle.fill" : "circle")
                                Text("Tuyến \(rt.index + 1): \(rt.summary)")
                                Spacer()
                            }
                            .font(.subheadline)
                            .padding(8)
                            .background((rt.active == true) ? Color.blue.opacity(0.16) : Color(.tertiarySystemFill))
                            .foregroundColor((rt.active == true) ? .blue : .primary)
                            .cornerRadius(10)
                        }
                        .buttonStyle(.plain)
                    }
                }

                HStack(spacing: 10) {
                    Button {
                        Task { await client.sendControl("route_expand") }
                    } label: {
                        Text("Mở bản đồ trên xe")
                            .font(.subheadline.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 9)
                            .background(Color(.tertiarySystemFill))
                            .foregroundColor(.blue)
                            .cornerRadius(10)
                    }
                    Button {
                        Task { await client.clearRoute() }
                    } label: {
                        Text("Kết thúc")
                            .font(.subheadline.weight(.semibold))
                            .padding(.horizontal, 16)
                            .padding(.vertical, 9)
                            .background(Color.red.opacity(0.16))
                            .foregroundColor(.red)
                            .cornerRadius(10)
                    }
                }
                .buttonStyle(.plain)
            }
            if let steps = client.activeRouteResp?.steps, !steps.isEmpty {
                ForEach(steps) { st in
                    HStack {
                        Text("\(st.arrow ?? "↑") \(st.text)").font(.subheadline)
                        Spacer()
                        Text(st.dist ?? "").font(.caption).foregroundColor(.secondary)
                    }
                }
            }
        } header: {
            Text("Lộ trình đang chạy trên xe")
        }
    }

    private var placesListSection: some View {
        Section {
            ForEach(displayedPlaces) { place in
                Button {
                    pickPlace(place)
                } label: {
                    HStack(spacing: 12) {
                        Circle()
                            .fill(isRecent(place) ? Color(.tertiarySystemFill) : Color.blue.opacity(0.16))
                            .frame(width: 34, height: 34)
                            .overlay(
                                Image(systemName: isRecent(place) ? "clock.fill" : "mappin.and.ellipse")
                                    .font(.subheadline)
                                    .foregroundColor(isRecent(place) ? .secondary : .blue)
                            )
                        VStack(alignment: .leading, spacing: 2) {
                            Text(place.name).foregroundColor(.primary).font(.body)
                            if let sub = place.subtitle, !sub.isEmpty {
                                Text(sub).foregroundColor(.secondary).font(.caption).lineLimit(1)
                            }
                        }
                        Spacer()
                        Image(systemName: "chevron.right").font(.caption).foregroundColor(.secondary)
                    }
                }
            }
        } header: {
            HStack {
                if let slot = assignSlot {
                    Text("Chọn vị trí cho \(slot == "home" ? "Nhà riêng" : "Cơ quan")")
                    Spacer()
                    Button("Hủy") { assignSlot = nil }.textCase(nil)
                } else {
                    Text(destQuery.trimmingCharacters(in: .whitespaces).isEmpty ? "Gần đây & Địa điểm Offline VN" : "Kết quả gợi ý")
                }
            }
        }
    }

    private var displayedPlaces: [PlaceResult] {
        if !placeSuggestions.isEmpty || !destQuery.trimmingCharacters(in: .whitespaces).isEmpty {
            return placeSuggestions
        }
        var seen = Set<String>()
        var combined: [PlaceResult] = []
        for r in client.recentPlaces where !seen.contains(r.name.lowercased()) {
            seen.insert(r.name.lowercased())
            combined.append(r)
        }
        for s in client.suggestedPlaces where !seen.contains(s.name.lowercased()) {
            seen.insert(s.name.lowercased())
            combined.append(s)
        }
        return combined
    }

    private func isRecent(_ p: PlaceResult) -> Bool {
        client.recentPlaces.contains { $0.name.lowercased() == p.name.lowercased() }
    }

    private func favoriteSlotButton(
        title: String,
        sub: String,
        icon: String,
        color: Color,
        hasPlace: Bool,
        onTap: @escaping () -> Void,
        onEdit: @escaping () -> Void
    ) -> some View {
        ZStack(alignment: .topTrailing) {
            Button(action: onTap) {
                VStack(spacing: 5) {
                    Circle()
                        .fill(color)
                        .frame(width: 34, height: 34)
                        .overlay(Image(systemName: icon).foregroundColor(.white).font(.subheadline))
                    Text(title).font(.caption.weight(.semibold)).foregroundColor(.primary).lineLimit(1)
                    Text(sub).font(.caption2).foregroundColor(.secondary).lineLimit(1)
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 8)
                .background(Color(.tertiarySystemFill))
                .cornerRadius(12)
            }
            .buttonStyle(.plain)

            if hasPlace {
                Button(action: onEdit) {
                    Image(systemName: "pencil.circle.fill")
                        .font(.caption)
                        .foregroundColor(.blue)
                        .padding(4)
                }
                .buttonStyle(.plain)
            }
        }
    }

    private func refreshDefaultPlaces() {
        placeSuggestions = []
    }

    private func runPlaceAutocomplete(_ query: String) {
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty {
            placeSuggestions = []
            return
        }
        Task {
            let found = await client.searchPlaces(trimmed)
            await MainActor.run {
                if destQuery.trimmingCharacters(in: .whitespacesAndNewlines) == trimmed {
                    placeSuggestions = found
                }
            }
        }
    }

    private func tapPreset(_ slot: String, current: PlaceResult?) {
        if let p = current {
            sendRoute(place: p, query: nil)
        } else {
            startAssign(slot)
        }
    }

    private func startAssign(_ slot: String) {
        assignSlot = slot
    }

    private func pickPlace(_ place: PlaceResult) {
        if let slot = assignSlot {
            assignSlot = nil
            destQuery = ""
            placeSuggestions = []
            Task { await client.savePreset(slot: slot, place: place) }
            return
        }
        sendRoute(place: place, query: nil)
    }

    private func submitDestination() {
        let q = destQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else { return }
        if assignSlot != nil {
            runPlaceAutocomplete(q)
            return
        }
        if let first = placeSuggestions.first {
            sendRoute(place: first, query: nil)
        } else {
            sendRoute(place: nil, query: q)
        }
    }

    private func decodeLink(autoGo: Bool) {
        let q = linkText.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else {
            linkHint = "Hãy dán link trước"
            return
        }
        if autoGo {
            linkHint = "Đang gửi lên xe..."
            sendRoute(place: nil, query: q)
            return
        }
        linkHint = "Đang giải mã..."
        Task {
            let found = await client.searchPlaces(q)
            if let first = found.first {
                linkHint = "Đã lấy: \(first.name)"
                destQuery = first.name
                placeSuggestions = found
            } else {
                linkHint = "Không trích được tọa độ"
            }
        }
    }

    private func sendRoute(place: PlaceResult?, query: String?) {
        isRouting = true
        routeError = nil
        Task {
            let resp = await client.startRoute(originQuery: originQuery, viaQuery: viaQuery, place: place, destQuery: query)
            isRouting = false
            if resp?.ok != true {
                routeError = resp?.error ?? "Không tính được đường"
            }
        }
    }
}
