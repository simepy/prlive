import AppIntents
import SwiftUI
import WidgetKit

struct PRLiveWidget: Widget {
    let kind = "PRLiveWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: Provider()) { entry in
            PRLiveWidgetView(entry: entry)
                .containerBackground(Color("WidgetBackground"), for: .widget)
        }
        .configurationDisplayName("P+R availability")
        .description("Live free spaces in your favorite Park & Ride.")
        .supportedFamilies([
            .systemSmall, .systemMedium, .systemLarge,
            .accessoryCircular, .accessoryRectangular, .accessoryInline,
        ])
    }
}

struct PRLiveWidgetView: View {
    @Environment(\.widgetFamily) private var family
    let entry: ParkEntry

    var body: some View {
        switch family {
        case .accessoryCircular: CircularView(park: entry.parks.first)
        case .accessoryRectangular: RectangularView(parks: Array(entry.parks.prefix(3)))
        case .accessoryInline: InlineView(park: entry.parks.first)
        case .systemSmall: SmallView(entry: entry)
        case .systemLarge: ListView(entry: entry, maxRows: 8)
        default: ListView(entry: entry, maxRows: 4)
        }
    }
}

// MARK: - Home screen

private struct Header: View {
    let updatedAt: Date?
    var showsTime = true

    var body: some View {
        HStack(spacing: 4) {
            Text(verbatim: "P+R Live")
                .font(.subheadline.bold())
                .foregroundStyle(Color.accentColor)
                .lineLimit(1)
                .fixedSize()
            Spacer(minLength: 4)
            if showsTime, let updatedAt {
                Text(updatedAt, style: .time)
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
            Button(intent: RefreshIntent()) {
                Image(systemName: "arrow.clockwise")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(.secondary)
                    .frame(width: 24, height: 24)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(Text("Refresh"))
        }
    }
}

private struct SmallView: View {
    let entry: ParkEntry

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Header(updatedAt: entry.updatedAt, showsTime: false)
            Spacer(minLength: 0)
            if let park = entry.parks.first {
                HStack(alignment: .firstTextBaseline, spacing: 4) {
                    Text(park.countText ?? "–")
                        .font(.system(size: 40, weight: .bold, design: .rounded))
                        .foregroundStyle(park.level.color)
                        .contentTransition(.numericText())
                    if park.available != nil, let total = park.total {
                        Text(verbatim: "/ \(total)")
                            .font(.caption.weight(.medium))
                            .foregroundStyle(.secondary)
                    }
                }
                .minimumScaleFactor(0.6)
                .lineLimit(1)
                if park.isClosed || park.available.map({ $0 <= 0 }) ?? true {
                    AvailabilityLabel(park: park)
                        .font(.caption)
                        .foregroundStyle(park.level.color)
                }
                Text(park.name)
                    .font(.subheadline.weight(.semibold))
                    .lineLimit(2)
                if let updatedAt = entry.updatedAt {
                    Text(updatedAt, style: .time)
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
            } else {
                EmptyMessage()
            }
        }
    }
}

private struct ListView: View {
    let entry: ParkEntry
    let maxRows: Int

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Header(updatedAt: entry.updatedAt)
            if entry.parks.isEmpty {
                Spacer(minLength: 0)
                EmptyMessage()
                Spacer(minLength: 0)
            } else {
                ForEach(entry.parks.prefix(maxRows)) { park in
                    ParkRow(park: park)
                        .frame(maxHeight: 34)
                        .frame(maxHeight: .infinity)
                }
            }
        }
    }
}

private struct ParkRow: View {
    let park: ParkItem

    var body: some View {
        HStack(spacing: 8) {
            Circle()
                .fill(park.level.color)
                .frame(width: 9, height: 9)
            Text(park.name)
                .font(.subheadline)
                .lineLimit(1)
            if park.isFavorite {
                Image(systemName: "star.fill")
                    .font(.caption2)
                    .foregroundStyle(.yellow)
            }
            Spacer(minLength: 4)
            Group {
                if park.isClosed {
                    Text("Closed")
                } else if let available = park.available, available <= 0 {
                    Text("Full")
                } else {
                    Text(park.countText ?? "–")
                        .contentTransition(.numericText())
                }
            }
            .font(.subheadline.bold().monospacedDigit())
            .foregroundStyle(park.level.color)
        }
    }
}

/// Shown instead of a count when the car park is full or has no live data.
private struct AvailabilityLabel: View {
    let park: ParkItem

    var body: some View {
        if park.isClosed {
            Text("Closed")
        } else if park.available == nil {
            Text("No real-time data")
        } else {
            Text("Full")
        }
    }
}

private struct EmptyMessage: View {
    var body: some View {
        Text("Open P+R Live to load car parks.")
            .font(.caption)
            .foregroundStyle(.secondary)
    }
}

// MARK: - Lock screen

private struct CircularView: View {
    let park: ParkItem?

    var body: some View {
        if let park, let available = park.available {
            Gauge(value: Double(available), in: 0...Double(max(park.total ?? available, 1))) {
                Text(verbatim: "P+R")
            } currentValueLabel: {
                Text(verbatim: park.countText ?? "\(available)")
            }
            .gaugeStyle(.accessoryCircular)
        } else {
            ZStack {
                AccessoryWidgetBackground()
                Text(verbatim: "P+R").font(.headline)
            }
        }
    }
}

private struct RectangularView: View {
    let parks: [ParkItem]

    var body: some View {
        VStack(alignment: .leading, spacing: 1) {
            if parks.isEmpty {
                Text(verbatim: "P+R Live").font(.headline)
                EmptyMessage()
            }
            ForEach(parks) { park in
                HStack {
                    Text(park.name).lineLimit(1)
                    Spacer(minLength: 4)
                    if park.isClosed {
                        Text("Closed").bold()
                    } else if let available = park.available, available <= 0 {
                        Text("Full").bold()
                    } else {
                        Text(park.countText ?? "–").bold().monospacedDigit()
                    }
                }
                .font(.caption)
            }
        }
    }
}

private struct InlineView: View {
    let park: ParkItem?

    var body: some View {
        if let park {
            if let count = park.countText {
                Text(verbatim: "P+R \(park.name): \(count)")
            } else {
                Text(verbatim: "P+R \(park.name): –")
            }
        } else {
            Text(verbatim: "P+R Live")
        }
    }
}

#Preview(as: .systemMedium) {
    PRLiveWidget()
} timeline: {
    ParkEntry.preview
}
