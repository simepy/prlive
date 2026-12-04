import Shared
import SwiftUI
import WidgetKit

enum Level {
    case high, medium, low, full, closed, unknown

    init(_ level: AvailabilityLevel) {
        switch level {
        case .high: self = .high
        case .medium: self = .medium
        case .low: self = .low
        case .full: self = .full
        case .closed: self = .closed
        default: self = .unknown
        }
    }

    var color: Color {
        switch self {
        case .high: Color(light: 0x1E8E3E, dark: 0x81C995)
        case .medium: Color(light: 0xB06000, dark: 0xFDD663)
        case .low: Color(light: 0xD84315, dark: 0xFFAB91)
        case .full, .closed: Color(light: 0xC5221F, dark: 0xF28B82)
        case .unknown: Color(light: 0x6B7280, dark: 0x9AA0A6)
        }
    }
}

struct ParkItem: Identifiable, Hashable {
    let id: String
    let name: String
    let available: Int?
    let total: Int?
    let level: Level
    let isFavorite: Bool
    var isClosed = false
    var isEstimate = false

    /// Free spaces as shown, with "≈" for estimates; nil when unknown.
    var countText: String? { available.map { isEstimate ? "≈\($0)" : "\($0)" } }
}

struct ParkEntry: TimelineEntry {
    let date: Date
    let parks: [ParkItem]
    let updatedAt: Date?

    init(date: Date = .now, parks: [ParkItem], updatedAt: Date?) {
        self.date = date
        self.parks = parks
        self.updatedAt = updatedAt
    }

    init(content: WidgetContent) {
        self.init(
            parks: content.parks.map { park in
                ParkItem(
                    id: park.id,
                    name: park.name,
                    available: park.available >= 0 ? Int(park.available) : nil,
                    total: park.total >= 0 ? Int(park.total) : nil,
                    level: Level(park.level),
                    isFavorite: park.isFavorite,
                    isClosed: park.isClosed,
                    isEstimate: park.isEstimate
                )
            },
            updatedAt: content.fetchedAtEpochMs > 0
                ? Date(timeIntervalSince1970: Double(content.fetchedAtEpochMs) / 1000)
                : nil
        )
    }

    static let preview = ParkEntry(
        parks: [
            ParkItem(id: "1", name: "Vaise 1", available: 360, total: 507, level: .high, isFavorite: true),
            ParkItem(id: "2", name: "Vaulx en Velin La Soie", available: 42, total: 470, level: .medium, isFavorite: true),
            ParkItem(id: "3", name: "Mermoz Pinel", available: 8, total: 316, level: .low, isFavorite: false),
            ParkItem(id: "4", name: "Saint-Priest Bel Air", available: 0, total: 123, level: .full, isFavorite: false),
            ParkItem(id: "5", name: "Parilly", available: 164, total: 298, level: .high, isFavorite: false),
        ],
        updatedAt: .now
    )
}

extension Color {
    init(light: UInt32, dark: UInt32) {
        self.init(uiColor: UIColor { traits in
            UIColor(rgb: traits.userInterfaceStyle == .dark ? dark : light)
        })
    }
}

private extension UIColor {
    convenience init(rgb: UInt32) {
        self.init(
            red: CGFloat((rgb >> 16) & 0xFF) / 255,
            green: CGFloat((rgb >> 8) & 0xFF) / 255,
            blue: CGFloat(rgb & 0xFF) / 255,
            alpha: 1
        )
    }
}
