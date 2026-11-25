import UIKit
import ComposeApp

class SceneDelegate: UIResponder, UIWindowSceneDelegate {

    var window: UIWindow?

    func scene(
        _ scene: UIScene,
        willConnectTo session: UISceneSession,
        options connectionOptions: UIScene.ConnectionOptions
    ) {
        guard let windowScene = scene as? UIWindowScene else { return }
        let window = UIWindow(windowScene: windowScene)
        window.rootViewController = MainViewControllerKt.MainViewController()
        window.makeKeyAndVisible()
        self.window = window

        connectionOptions.userActivities.forEach(openLink(from:))
        openLinks(from: connectionOptions.urlContexts)
    }

    func sceneDidBecomeActive(_ scene: UIScene) {
        (UIApplication.shared.delegate as? AppDelegate)?.registerForPushIfAuthorized()
    }

    func scene(_ scene: UIScene, continue userActivity: NSUserActivity) {
        openLink(from: userActivity)
    }

    func scene(_ scene: UIScene, openURLContexts URLContexts: Set<UIOpenURLContext>) {
        openLinks(from: URLContexts)
    }

    private func openLink(from userActivity: NSUserActivity) {
        guard userActivity.activityType == NSUserActivityTypeBrowsingWeb,
              let url = userActivity.webpageURL else { return }
        _ = MainViewControllerKt.openTrackLink(url: url.absoluteString)
    }

    private func openLinks(from contexts: Set<UIOpenURLContext>) {
        contexts.forEach { _ = MainViewControllerKt.openTrackLink(url: $0.url.absoluteString) }
    }
}
