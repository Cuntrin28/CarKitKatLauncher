import Foundation
import Network
import Combine

@MainActor
final class CarClient: NSObject, ObservableObject {
    @Published var baseUrl: String {
        didSet { UserDefaults.standard.set(baseUrl, forKey: savedHostKey) }
    }
    @Published var isConnected: Bool = false
    @Published var isScanning: Bool = false
    @Published var statusMessage: String = "Đang tìm đầu xe..."
    @Published var status: CarStatus = CarStatus()
    @Published var localMedia: [LocalMediaItem] = []
    @Published var ytHistory: YtHistoryResponse = YtHistoryResponse(ok: true, results: [], played: [], searches: [])
    @Published var homePreset: PlaceResult?
    @Published var workPreset: PlaceResult?
    @Published var recentPlaces: [PlaceResult] = []
    @Published var suggestedPlaces: [PlaceResult] = []
    @Published var activeRouteResp: RouteGoResponse?
    @Published var discoveredHosts: [String] = []

    private let savedHostKey = "carplay_ios_saved_base_url"
    private let localMediaCacheKey = "carplay_ios_local_media_cache"
    private var pollTimer: Timer?
    private var nsb: NetServiceBrowser?
    private var resolvingServices: [NetService] = []
    private let quickSession: URLSession = {
        let cfg = URLSessionConfiguration.ephemeral
        cfg.timeoutIntervalForRequest = 1.2
        cfg.timeoutIntervalForResource = 1.5
        cfg.waitsForConnectivity = false
        return URLSession(configuration: cfg)
    }()
    private let apiSession: URLSession = {
        let cfg = URLSessionConfiguration.default
        cfg.timeoutIntervalForRequest = 12.0
        cfg.timeoutIntervalForResource = 25.0
        cfg.waitsForConnectivity = false
        return URLSession(configuration: cfg)
    }()

    override init() {
        let saved = UserDefaults.standard.string(forKey: "carplay_ios_saved_base_url") ?? "http://192.168.43.1:8080"
        self.baseUrl = saved
        super.init()
        loadOfflineCaches()
        startPolling()
        Task { await autoDiscoverCar() }
    }

    deinit {
        pollTimer?.invalidate()
        nsb?.stop()
    }

    func loadOfflineCaches() {
        homePreset = OfflinePlaceStore.shared.loadLocalPreset("home")
        workPreset = OfflinePlaceStore.shared.loadLocalPreset("work")
        recentPlaces = OfflinePlaceStore.shared.loadLocalRecent()
        suggestedPlaces = OfflinePlaceStore.shared.searchOffline("", limit: 15)
        if let raw = UserDefaults.standard.data(forKey: localMediaCacheKey),
           let items = try? JSONDecoder().decode([LocalMediaItem].self, from: raw) {
            localMedia = items
        }
    }

    func startPolling() {
        pollTimer?.invalidate()
        pollTimer = Timer.scheduledTimer(withTimeInterval: 1.5, repeats: true) { [weak self] _ in
            guard let self = self else { return }
            Task { @MainActor in
                await self.refreshStatus()
            }
        }
    }

    func connectManual(hostInput: String) {
        var clean = hostInput.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return }
        if !clean.lowercased().hasPrefix("http://") && !clean.lowercased().hasPrefix("https://") {
            clean = "http://\(clean)"
        }
        if !clean.dropFirst(7).contains(":") {
            clean += ":8080"
        }
        if clean.hasSuffix("/") {
            clean.removeLast()
        }
        baseUrl = clean
        statusMessage = "Đang thử kết nối \(clean)..."
        Task {
            if await pingHost(clean) {
                isConnected = true
                statusMessage = "Đã kết nối \(clean)"
                await syncAllFromCar()
            } else {
                isConnected = false
                statusMessage = "Chưa thấy đầu xe tại \(clean)"
            }
        }
    }

    func autoDiscoverCar() async {
        guard !isScanning else { return }
        isScanning = true
        statusMessage = "Đang tự dò đầu xe (Wi-Fi / Hotspot)..."
        startBonjourDiscovery()

        let candidates = buildDiscoveryCandidates()
        var foundUrl: String?
        await withTaskGroup(of: String?.self) { group in
            for url in candidates {
                group.addTask { [weak self] in
                    guard let self = self else { return nil }
                    let ok = await self.pingHost(url)
                    return ok ? url : nil
                }
            }
            for await res in group {
                if let url = res {
                    if !discoveredHosts.contains(url) {
                        discoveredHosts.append(url)
                    }
                    if foundUrl == nil {
                        foundUrl = url
                    }
                }
            }
        }

        if let hit = foundUrl {
            baseUrl = hit
            isConnected = true
            statusMessage = "Đã kết nối đầu xe (\(hit.replacingOccurrences(of: "http://", with: "")))"
            await syncAllFromCar()
        } else if !isConnected {
            statusMessage = "Chưa tìm thấy đầu xe — hãy kết nối Wi-Fi/Hotspot với xe"
        }
        isScanning = false
    }

    private func startBonjourDiscovery() {
        nsb?.stop()
        resolvingServices.removeAll()
        let browser = NetServiceBrowser()
        browser.delegate = self
        browser.searchForServices(ofType: "_carplay._tcp.", inDomain: "local.")
        nsb = browser
        DispatchQueue.main.asyncAfter(deadline: .now() + 4.0) { [weak self] in
            self?.nsb?.stop()
        }
    }

    private func buildDiscoveryCandidates() -> [String] {
        var hosts: [String] = []
        func addHost(_ h: String) {
            if !h.isEmpty && !hosts.contains(h) { hosts.append(h) }
        }
        if let current = URL(string: baseUrl)?.host {
            addHost(current)
        }
        addHost("192.168.43.1")   // Android Wi-Fi Hotspot
        addHost("192.168.49.1")   // SoftAP / Wi-Fi Direct
        addHost("192.168.44.1")   // Bluetooth PAN
        for idx in 2...14 {
            addHost("172.20.10.\(idx)") // iPhone Personal Hotspot / USB
        }
        for subnetHost in detectLocalWifiSubnetPrefixes() {
            addHost("\(subnetHost).1")
            for hostIdx in 2...25 {
                addHost("\(subnetHost).\(hostIdx)")
            }
        }
        let ports = [8080, 8081, 8082, 8888]
        var urls: [String] = []
        if !baseUrl.isEmpty { urls.append(baseUrl) }
        for h in hosts {
            for p in ports {
                let candidate = "http://\(h):\(p)"
                if !urls.contains(candidate) { urls.append(candidate) }
            }
        }
        return Array(urls.prefix(120))
    }

    private func detectLocalWifiSubnetPrefixes() -> [String] {
        var prefixes: [String] = []
        var ifaddr: UnsafeMutablePointer<ifaddrs>?
        guard getifaddrs(&ifaddr) == 0, let firstAddr = ifaddr else { return prefixes }
        defer { freeifaddrs(ifaddr) }
        for ptr in sequence(first: firstAddr, next: { $0.pointee.ifa_next }) {
            let flags = Int32(ptr.pointee.ifa_flags)
            guard (flags & IFF_UP) != 0, (flags & IFF_LOOPBACK) == 0 else { continue }
            guard let addr = ptr.pointee.ifa_addr, addr.pointee.sa_family == UInt8(AF_INET) else { continue }
            let name = String(cString: ptr.pointee.ifa_name)
            if name.hasPrefix("en") || name.hasPrefix("ap") || name.hasPrefix("bridge") {
                var hostname = [CChar](repeating: 0, count: Int(NI_MAXHOST))
                getnameinfo(addr, socklen_t(addr.pointee.sa_len), &hostname, socklen_t(hostname.count), nil, 0, NI_NUMERICHOST)
                let ip = String(cString: hostname)
                let segs = ip.split(separator: ".")
                if segs.count == 4 {
                    let prefix = "\(segs[0]).\(segs[1]).\(segs[2])"
                    if !prefixes.contains(prefix) { prefixes.append(prefix) }
                }
            }
        }
        return prefixes
    }

    private func pingHost(_ rootUrl: String) async -> Bool {
        guard let url = URL(string: "\(rootUrl)/api/ping") else { return false }
        var req = URLRequest(url: url, timeoutInterval: 1.2)
        req.httpMethod = "GET"
        do {
            let (data, resp) = try await quickSession.data(for: req)
            guard let http = resp as? HTTPURLResponse, http.statusCode == 200 else { return false }
            let decoded = try JSONDecoder().decode(CarPingResponse.self, from: data)
            return decoded.ok == true
        } catch {
            return false
        }
    }

    func syncAllFromCar() async {
        await refreshStatus()
        await loadLocalMedia()
        await loadYtHistory()
        await loadPresets()
    }

    func refreshStatus() async {
        guard let url = URL(string: "\(baseUrl)/api/status") else { return }
        do {
            let (data, resp) = try await quickSession.data(for: URLRequest(url: url, timeoutInterval: 1.5))
            guard let http = resp as? HTTPURLResponse, http.statusCode == 200 else {
                isConnected = false
                return
            }
            let st = try JSONDecoder().decode(CarStatus.self, from: data)
            self.status = st
            if !isConnected {
                isConnected = true
                statusMessage = "Đã kết nối \(baseUrl.replacingOccurrences(of: "http://", with: ""))"
                Task { await syncAllFromCar() }
            }
        } catch {
            isConnected = false
        }
    }

    func loadLocalMedia() async {
        guard let url = URL(string: "\(baseUrl)/api/local/list") else { return }
        do {
            let (data, _) = try await apiSession.data(from: url)
            let res = try JSONDecoder().decode(LocalMediaResponse.self, from: data)
            if let items = res.items {
                localMedia = items
                if let encoded = try? JSONEncoder().encode(items) {
                    UserDefaults.standard.set(encoded, forKey: localMediaCacheKey)
                }
            }
        } catch {
        }
    }

    func loadYtHistory() async {
        guard let url = URL(string: "\(baseUrl)/api/yt/history") else { return }
        do {
            let (data, _) = try await apiSession.data(from: url)
            let res = try JSONDecoder().decode(YtHistoryResponse.self, from: data)
            if res.ok == true {
                ytHistory = YtHistoryResponse(
                    ok: true,
                    results: (res.results?.isEmpty == false) ? res.results : ytHistory.results,
                    played: res.played ?? [],
                    searches: res.searches ?? []
                )
            }
        } catch {
        }
    }

    func loadPresets() async {
        guard let url = URL(string: "\(baseUrl)/api/route/presets") else { return }
        do {
            let (data, _) = try await apiSession.data(from: url)
            let res = try JSONDecoder().decode(RoutePresetsResponse.self, from: data)
            if res.ok == true {
                if let h = res.home {
                    homePreset = h
                    OfflinePlaceStore.shared.saveLocalPreset("home", place: h)
                }
                if let w = res.work {
                    workPreset = w
                    OfflinePlaceStore.shared.saveLocalPreset("work", place: w)
                }
                if let r = res.recent, !r.isEmpty { recentPlaces = r }
                if let s = res.suggested, !s.isEmpty { suggestedPlaces = s }
            }
        } catch {
        }
    }

    func sendControl(_ action: String, positionMs: Int64? = nil) async {
        var body: [String: Any] = ["action": action]
        if let pos = positionMs { body["positionMs"] = pos }
        _ = await postJson(path: "/api/control", body: body)
        await refreshStatus()
    }

    func playLocal(_ item: LocalMediaItem) async {
        _ = await postJson(path: "/api/local/play", body: ["input": item.uri])
        await refreshStatus()
    }

    func playYouTube(input: String, title: String = "") async {
        _ = await postJson(path: "/api/play", body: ["input": input, "title": title])
        try? await Task.sleep(nanoseconds: 400_000_000)
        await loadYtHistory()
        await refreshStatus()
    }

    func searchYouTube(_ query: String) async -> (items: [YtSearchItem], error: String?) {
        guard let encoded = query.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed),
              let url = URL(string: "\(baseUrl)/api/search?q=\(encoded)&newest=0") else {
            return ([], "Từ khóa không hợp lệ")
        }
        do {
            let (data, _) = try await apiSession.data(from: url)
            let res = try JSONDecoder().decode(YtSearchResponse.self, from: data)
            if res.ok == true {
                let items = res.items ?? []
                ytHistory = YtHistoryResponse(ok: true, results: items, played: ytHistory.played, searches: ytHistory.searches)
                return (items, nil)
            }
            return ([], res.error ?? "Không tìm thấy kết quả")
        } catch {
            return ([], "Cần kết nối mạng trên đầu xe để tìm YouTube mới (nhưng tab Nhạc trên xe & Bản đồ Offline vẫn dùng bình thường)")
        }
    }

    func searchPlaces(_ query: String) async -> [PlaceResult] {
        let localMatches = OfflinePlaceStore.shared.searchOffline(query, limit: 25)
        guard isConnected,
              let encoded = query.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed),
              let url = URL(string: "\(baseUrl)/api/route/search?q=\(encoded)") else {
            return localMatches
        }
        do {
            let (data, _) = try await apiSession.data(from: url)
            let res = try JSONDecoder().decode(PlaceSearchResponse.self, from: data)
            if res.ok == true, let remote = res.places, !remote.isEmpty {
                return remote
            }
        } catch {
        }
        return localMatches
    }

    func startRoute(originQuery: String, viaQuery: String, place: PlaceResult?, destQuery: String?) async -> RouteGoResponse? {
        var body: [String: Any] = [
            "originQuery": originQuery,
            "viaQuery": viaQuery
        ]
        if let p = place {
            body["destLat"] = p.lat
            body["destLon"] = p.lon
            body["destName"] = p.name
            OfflinePlaceStore.shared.recordRecent(p)
            recentPlaces = OfflinePlaceStore.shared.loadLocalRecent()
        } else if let dq = destQuery {
            if let coords = OfflinePlaceStore.extractCoordinates(from: dq) {
                body["destLat"] = coords.lat
                body["destLon"] = coords.lon
                body["destName"] = String(format: "Điểm %.4f, %.4f", coords.lat, coords.lon)
            } else {
                body["destQuery"] = dq
            }
        }
        guard let data = await postJson(path: "/api/route/go", body: body),
              let resp = try? JSONDecoder().decode(RouteGoResponse.self, from: data) else {
            return RouteGoResponse(ok: false, error: "Chưa kết nối tới màn xe — hãy nối Wi-Fi/Hotspot với đầu xe rồi thử lại", dest: nil, summary: nil, routes: nil, steps: nil)
        }
        activeRouteResp = resp
        await refreshStatus()
        await loadPresets()
        return resp
    }

    func selectRoute(index: Int) async {
        guard let data = await postJson(path: "/api/route/select", body: ["index": index]),
              let resp = try? JSONDecoder().decode(RouteGoResponse.self, from: data) else { return }
        activeRouteResp = resp
        await refreshStatus()
    }

    func clearRoute() async {
        _ = await postJson(path: "/api/route/clear", body: [:])
        activeRouteResp = nil
        await refreshStatus()
    }

    func savePreset(slot: String, place: PlaceResult) async {
        OfflinePlaceStore.shared.saveLocalPreset(slot, place: place)
        if slot == "home" { homePreset = place } else { workPreset = place }
        _ = await postJson(path: "/api/route/preset", body: [
            "slot": slot,
            "name": place.name,
            "subtitle": place.subtitle ?? "",
            "lat": place.lat,
            "lon": place.lon
        ])
        await loadPresets()
    }

    private func postJson(path: String, body: [String: Any]) async -> Data? {
        guard let url = URL(string: "\(baseUrl)\(path)"),
              let payload = try? JSONSerialization.data(withJSONObject: body) else { return nil }
        var req = URLRequest(url: url, timeoutInterval: 15.0)
        req.httpMethod = "POST"
        req.setValue("application/json; charset=utf-8", forHTTPHeaderField: "Content-Type")
        req.httpBody = payload
        do {
            let (data, _) = try await apiSession.data(for: req)
            return data
        } catch {
            return nil
        }
    }
}

extension CarClient: NetServiceBrowserDelegate, NetServiceDelegate {
    nonisolated func netServiceBrowser(_ browser: NetServiceBrowser, didFind service: NetService, moreComing: Bool) {
        Task { @MainActor in
            service.delegate = self
            resolvingServices.append(service)
            service.resolve(withTimeout: 3.0)
        }
    }

    nonisolated func netServiceDidResolveAddress(_ sender: NetService) {
        let host = sender.hostName
        let port = sender.port
        guard let addrDataList = sender.addresses else { return }
        var resolvedIp: String?
        for data in addrDataList {
            data.withUnsafeBytes { rawPtr in
                guard let addrPtr = rawPtr.baseAddress?.assumingMemoryBound(to: sockaddr.self) else { return }
                if addrPtr.pointee.sa_family == UInt8(AF_INET) {
                    var hostBuf = [CChar](repeating: 0, count: Int(NI_MAXHOST))
                    getnameinfo(addrPtr, socklen_t(addrPtr.pointee.sa_len), &hostBuf, socklen_t(hostBuf.count), nil, 0, NI_NUMERICHOST)
                    let candidate = String(cString: hostBuf)
                    if !candidate.isEmpty && !candidate.hasPrefix("127.") {
                        resolvedIp = candidate
                    }
                }
            }
            if resolvedIp != nil { break }
        }
        let targetHost = resolvedIp ?? host
        Task { @MainActor in
            guard let h = targetHost, port > 0 else { return }
            let url = "http://\(h):\(port)"
            if !discoveredHosts.contains(url) {
                discoveredHosts.insert(url, at: 0)
            }
            if !isConnected {
                baseUrl = url
                if await pingHost(url) {
                    isConnected = true
                    statusMessage = "Đã tự tìm thấy đầu xe (\(h))"
                    await syncAllFromCar()
                }
            }
        }
    }
}
