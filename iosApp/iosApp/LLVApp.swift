import SwiftUI
import UIKit
import Shared

/// iOS 進入點：整個畫面由 Kotlin（Compose Multiplatform）繪製。
@main
struct LLVApp: App {
    var body: some Scene {
        WindowGroup {
            ComposeView()
                // 由 Compose 自己處理安全區域與鍵盤（Scaffold 內已套用 insets）
                .ignoresSafeArea()
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
