import Foundation

struct CarPingResponse: Codable {
    let ok: Bool?
    let app: String?
    let version: String?
    let port: Int?
}

struct CarStatus: Codable {
    var title: String = "Chưa phát video"
    var playing: Bool = false
    var positionMs: Double = 0
    var durationMs: Double = 0
    var speedKmh: Int = 0
    var fullscreen: Bool = false
    var volume: Int = 50
    var bgAudio: Bool = true
    var gpsLocked: Bool = false
    var routeActive: Bool = false
    var routeDest: String = ""
    var routeNextTurn: String = ""
    var routeNextDist: String = ""
    var routeSummary: String = ""
    var routeIndex: Int = 0
    var routeCount: Int = 0
}

struct LocalMediaItem: Codable, Identifiable, Hashable {
    let uri: String
    let title: String
    let subtitle: String?
    let duration: String?
    let isVideo: Bool?

    var id: String { uri.isEmpty ? title : uri }
}

struct LocalMediaResponse: Codable {
    let ok: Bool?
    let items: [LocalMediaItem]?
}

struct YtSearchItem: Codable, Identifiable, Hashable {
    let videoId: String
    let title: String
    let author: String?
    let duration: String?
    let published: String?

    var id: String { videoId }
}

struct YtSearchResponse: Codable {
    let ok: Bool?
    let items: [YtSearchItem]?
    let error: String?
}

struct YtHistoryResponse: Codable {
    let ok: Bool?
    let results: [YtSearchItem]?
    let played: [YtSearchItem]?
    let searches: [String]?
}

struct PlaceResult: Codable, Identifiable, Hashable {
    let name: String
    let subtitle: String?
    let lat: Double
    let lon: Double

    var id: String { "\(name)_\(lat)_\(lon)" }
}

struct PlaceSearchResponse: Codable {
    let ok: Bool?
    let places: [PlaceResult]?
    let error: String?
}

struct RoutePresetsResponse: Codable {
    let ok: Bool?
    let home: PlaceResult?
    let work: PlaceResult?
    let recent: [PlaceResult]?
    let suggested: [PlaceResult]?
}

struct RouteOptionItem: Codable, Identifiable, Hashable {
    let index: Int
    let summary: String
    let roads: String?
    let active: Bool?

    var id: String { index }
}

struct RouteStepItem: Codable, Identifiable, Hashable {
    let arrow: String?
    let text: String
    let dist: String?

    var id: String { "\(arrow ?? "")_\(text)_\(dist ?? "")" }
}

struct RouteGoResponse: Codable {
    let ok: Bool?
    let error: String?
    let dest: String?
    let summary: String?
    let routes: [RouteOptionItem]?
    let steps: [RouteStepItem]?
}
