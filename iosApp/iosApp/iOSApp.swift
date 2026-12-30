import SwiftUI
import UIKit
import SharedUI

@main
struct OrbitaIOSApp: App {
    init() {
        MainViewControllerKt.registerBackgroundRefresh()
        NotificationCenter.default.addObserver(
            forName: Notification.Name("OrbitaSetAppIcon"),
            object: nil,
            queue: .main
        ) { notification in
            let payload = notification.object as? String
            let target: String? = payload == "AppIconDark" ? "AppIconDark" : nil
            if UIApplication.shared.alternateIconName != target {
                UIApplication.shared.setAlternateIconName(target) { _ in }
            }
        }
    }

    var body: some Scene {
        WindowGroup {
            ComposeView()
                .ignoresSafeArea(.all)
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
