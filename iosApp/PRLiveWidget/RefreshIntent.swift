import AppIntents
import Shared
import WidgetKit

/// Widget refresh button: fetches fresh data; WidgetKit then reloads the timeline.
struct RefreshIntent: AppIntent {
    static let title: LocalizedStringResource = "Refresh"
    static let isDiscoverable = false

    func perform() async throws -> some IntentResult {
        await withCheckedContinuation { continuation in
            Provider.dataSource.refresh { continuation.resume() }
        }
        return .result()
    }
}
