import Shared
import WidgetKit

/// Supplies widget timelines from the shared Kotlin data layer.
struct Provider: TimelineProvider {
    static let dataSource = WidgetDataSource()
    private static let maxItems: Int32 = 8
    private static let refreshInterval: TimeInterval = 15 * 60

    func placeholder(in context: Context) -> ParkEntry {
        .preview
    }

    func getSnapshot(in context: Context, completion: @escaping (ParkEntry) -> Void) {
        if context.isPreview {
            completion(.preview)
            return
        }
        let entry = ParkEntry(content: Self.dataSource.cached(limit: Self.maxItems))
        completion(entry.parks.isEmpty ? .preview : entry)
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<ParkEntry>) -> Void) {
        Self.dataSource.load(limit: Self.maxItems) { content in
            let next = Date().addingTimeInterval(Self.refreshInterval)
            completion(Timeline(entries: [ParkEntry(content: content)], policy: .after(next)))
        }
    }
}
