import ComposeApp
import SwiftUI
import UIKit
import WidgetKit

/// Hosts the shared Compose Multiplatform UI.
struct ContentView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(onDataChanged: {
            WidgetCenter.shared.reloadAllTimelines()
        })
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
