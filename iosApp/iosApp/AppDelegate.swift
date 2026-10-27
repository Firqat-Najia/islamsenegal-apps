import UIKit
import ComposeApp
import FirebaseCore
import FirebaseCrashlytics

@main
class AppDelegate: UIResponder, UIApplicationDelegate {

    var window: UIWindow?

    func application(
        _ application: UIApplication,
        continue userActivity: NSUserActivity,
        restorationHandler: @escaping ([UIUserActivityRestoring]?) -> Void
    ) -> Bool {
        guard userActivity.activityType == NSUserActivityTypeBrowsingWeb,
              let url = userActivity.webpageURL else { return false }
        return MainViewControllerKt.openTrackLink(url: url.absoluteString)
    }

    func application(
        _ app: UIApplication,
        open url: URL,
        options: [UIApplication.OpenURLOptionsKey: Any] = [:]
    ) -> Bool {
        MainViewControllerKt.openTrackLink(url: url.absoluteString)
    }

    func applicationDidBecomeActive(_ application: UIApplication) {
        let defaults = UserDefaults.standard
        guard !defaults.bool(forKey: "deferredTrackLinkRead") else { return }
        defaults.set(true, forKey: "deferredTrackLinkRead")
        if UIPasteboard.general.hasStrings, let value = UIPasteboard.general.string {
            MainViewControllerKt.openDeferredTrackLink(url: value)
        }
    }

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?
    ) -> Bool {
        // Initialize Firebase
        FirebaseApp.configure()

        KoinHelperKt.doInitKoinWithViewModels()

        window = UIWindow(frame: UIScreen.main.bounds)
        let rootViewController = MainViewControllerKt.MainViewController()
        window?.rootViewController = rootViewController
        window?.makeKeyAndVisible()
        return true
    }
}
