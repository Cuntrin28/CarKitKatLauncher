import Foundation

final class OfflinePlaceStore {
    static let shared = OfflinePlaceStore()

    private var cachedPlaces: [PlaceResult] = []
    private var loaded = false

    private let homeKey = "carplay_ios_home_place"
    private let workKey = "carplay_ios_work_place"
    private let recentKey = "carplay_ios_recent_places"

    private init() {}

    func ensureLoaded() {
        guard !loaded else { return }
        loaded = true
        guard let url = Bundle.main.url(forResource: "offline_vn_places", withExtension: "tsv"),
              let raw = try? String(contentsOf: url, encoding: .utf8) else {
            return
        }
        var items: [PlaceResult] = []
        items.reserveCapacity(1900)
        raw.enumerateLines { line, _ in
            let parts = line.split(separator: "\t", omittingEmptySubsequences: false)
            guard parts.count >= 4 else { return }
            let name = String(parts[0]).trimmingCharacters(in: .whitespacesAndNewlines)
            let sub = String(parts[1]).trimmingCharacters(in: .whitespacesAndNewlines)
            guard !name.isEmpty,
                  let lat = Double(String(parts[2]).trimmingCharacters(in: .whitespacesAndNewlines)),
                  let lon = Double(String(parts[3]).trimmingCharacters(in: .whitespacesAndNewlines)) else {
                return
            }
            items.append(PlaceResult(name: name, subtitle: sub.isEmpty ? "Địa phương VN" : sub, lat: lat, lon: lon))
        }
        cachedPlaces = items
    }

    static func normalizeSearch(_ text: String) -> String {
        text
            .replacingOccurrences(of: "đ", with: "d")
            .replacingOccurrences(of: "Đ", with: "d")
            .folding(options: [.diacriticInsensitive, .caseInsensitive], locale: Locale(identifier: "vi_VN"))
            .lowercased()
            .trimmingCharacters(in: .whitespacesAndNewlines)
    }

    func searchOffline(_ query: String, limit: Int = 25) -> [PlaceResult] {
        ensureLoaded()
        let q = Self.normalizeSearch(query)
        if q.isEmpty {
            return Array(cachedPlaces.prefix(limit))
        }
        if let coords = Self.extractCoordinates(from: query) {
            return [PlaceResult(
                name: String(format: "Tọa độ %.5f, %.5f", coords.lat, coords.lon),
                subtitle: "Vị trí trích từ link / tọa độ",
                lat: coords.lat,
                lon: coords.lon
            )]
        }

        var scored: [(PlaceResult, Int)] = []
        for p in cachedPlaces {
            let nName = Self.normalizeSearch(p.name)
            let nSub = Self.normalizeSearch(p.subtitle ?? "")
            var score = 0
            if nName == q {
                score = 100
            } else if nName.hasPrefix(q) {
                score = 80
            } else if nName.contains(q) {
                score = 60
            } else if nSub.contains(q) {
                score = 30
            }
            if score > 0 {
                if nSub.contains("tinh") || nSub.contains("thanh pho") {
                    score += 8
                }
                scored.append((p, score))
            }
        }
        scored.sort { lhs, rhs in
            if lhs.1 != rhs.1 { return lhs.1 > rhs.1 }
            return lhs.0.name.count < rhs.0.name.count
        }
        return Array(scored.prefix(limit).map { $0.0 })
    }

    static func extractCoordinates(from input: String) -> (lat: Double, lon: Double)? {
        let trimmed = input.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }
        let patterns = [
            #"@(-?\d{1,2}\.\d+),(-?\d{1,3}\.\d+)"#,
            #"[?&](?:q|ll|sll|daddr)=([-+]?\d{1,2}\.\d+)(?:,|%2C)\s*([-+]?\d{1,3}\.\d+)"#,
            #"!3d(-?\d{1,2}\.\d+)!4d(-?\d{1,3}\.\d+)"#,
            #"^\s*(-?\d{1,2}\.\d+)\s*,\s*(-?\d{1,3}\.\d+)\s*$"#
        ]
        for pat in patterns {
            guard let regex = try? NSRegularExpression(pattern: pat, options: [.caseInsensitive]) else { continue }
            let range = NSRange(trimmed.startIndex..<trimmed.endIndex, in: trimmed)
            if let match = regex.firstMatch(in: trimmed, options: [], range: range),
               match.numberOfRanges >= 3,
               let r1 = Range(match.range(at: 1), in: trimmed),
               let r2 = Range(match.range(at: 2), in: trimmed),
               let lat = Double(trimmed[r1]),
               let lon = Double(trimmed[r2]),
               abs(lat) <= 90.0, abs(lon) <= 180.0 {
                return (lat, lon)
            }
        }
        return nil
    }

    func loadLocalPreset(_ slot: String) -> PlaceResult? {
        let key = slot == "home" ? homeKey : workKey
        guard let data = UserDefaults.standard.data(forKey: key) else { return nil }
        return try? JSONDecoder().decode(PlaceResult.self, from: data)
    }

    func saveLocalPreset(_ slot: String, place: PlaceResult?) {
        let key = slot == "home" ? homeKey : workKey
        if let place = place, let data = try? JSONEncoder().encode(place) {
            UserDefaults.standard.set(data, forKey: key)
        } else {
            UserDefaults.standard.removeObject(forKey: key)
        }
    }

    func loadLocalRecent() -> [PlaceResult] {
        guard let data = UserDefaults.standard.data(forKey: recentKey),
              let arr = try? JSONDecoder().decode([PlaceResult].self, from: data) else {
            return []
        }
        return arr
    }

    func recordRecent(_ place: PlaceResult) {
        var list = loadLocalRecent().filter { $0.name.lowercased() != place.name.lowercased() }
        list.insert(place, at: 0)
        if list.count > 10 {
            list = Array(list.prefix(10))
        }
        if let data = try? JSONEncoder().encode(list) {
            UserDefaults.standard.set(data, forKey: recentKey)
        }
    }
}
