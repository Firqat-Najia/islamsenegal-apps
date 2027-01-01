import UIKit
import ComposeApp
import FirebaseCore
import FirebaseCrashlytics
import FirebaseMessaging
import UserNotifications

@main
class AppDelegate: UIResponder, UIApplicationDelegate, UNUserNotificationCenterDelegate, MessagingDelegate {

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?
    ) -> Bool {
        // Initialize Firebase
        FirebaseApp.configure()
        UNUserNotificationCenter.current().delegate = self
        Messaging.messaging().delegate = self

        #if DEBUG
        KoinHelperKt.enablePlainHttpFixture()
        #endif
        KoinHelperKt.doInitKoinWithViewModels()
        MainViewControllerKt.observeFirstPlayback {
            self.requestPushPermission()
        }
        return true
    }

    private func requestPushPermission() {
        let center = UNUserNotificationCenter.current()
        center.getNotificationSettings { settings in
            guard settings.authorizationStatus == .notDetermined else { return }
            center.requestAuthorization(options: [.alert, .badge, .sound]) { granted, error in
                if let error = error {
                    NSLog("Notification authorization failed: %@", error.localizedDescription)
                }
                if granted {
                    self.registerForPushIfAuthorized()
                }
            }
        }
    }

    func registerForPushIfAuthorized() {
        UNUserNotificationCenter.current().getNotificationSettings { settings in
            guard settings.authorizationStatus == .authorized else { return }
            DispatchQueue.main.async {
                Messaging.messaging().isAutoInitEnabled = true
                UIApplication.shared.registerForRemoteNotifications()
            }
        }
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        Messaging.messaging().apnsToken = deviceToken
        Messaging.messaging().token { token, error in
            if let error = error {
                NSLog("FCM token retrieval failed: %@", error.localizedDescription)
            }
            if let token = token {
                self.registerPushTokenIfAuthorized(token)
            }
        }
    }

    func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
        NSLog("APNs registration failed: %@", error.localizedDescription)
    }

    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        guard let token = fcmToken, messaging.apnsToken != nil else { return }
        registerPushTokenIfAuthorized(token)
    }

    private func registerPushTokenIfAuthorized(_ token: String) {
        UNUserNotificationCenter.current().getNotificationSettings { settings in
            guard settings.authorizationStatus == .authorized else { return }
            DispatchQueue.main.async {
                MainViewControllerKt.registerPushToken(token: token)
            }
        }
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .list, .sound])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        if response.actionIdentifier == UNNotificationDefaultActionIdentifier,
           let value = response.notification.request.content.userInfo["trackId"] as? String,
           let trackId = Int32(value), trackId > 0 {
            // The existing link inbox retains cold taps through onboarding.
            DispatchQueue.main.async {
                _ = MainViewControllerKt.openTrackLink(url: "https://islamsenegal.com/a/\(trackId)")
                completionHandler()
            }
        } else {
            completionHandler()
        }
    }
}
