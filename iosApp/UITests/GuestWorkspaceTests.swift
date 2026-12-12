import XCTest

@MainActor
final class GuestWorkspaceTests: XCTestCase {
    private func launch(channels: String = "", fontScale: String = "100") -> XCUIApplication {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments += [
            "-AppleLanguages", "(ru)", "-AppleLocale", "ru_RU",
            "-app_language", "ru", "-channels", channels, "-font_scale_percent", fontScale,
            "-selected_channel", "twitchdev"
        ]
        app.launch()
        return app
    }

    private func control(_ title: String, in app: XCUIApplication) -> XCUIElement {
        let element = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@", title)).firstMatch
        XCTAssertTrue(element.waitForExistence(timeout: 20), "Missing control: \(title)")
        return element
    }

    private func capture(_ name: String) {
        // Compose publishes accessibility nodes just before UIKit presents the new frame.
        RunLoop.current.run(until: Date().addingTimeInterval(0.45))
        let screenshot = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        screenshot.name = name
        screenshot.lifetime = .keepAlways
        add(screenshot)
    }

    func testWelcomeAndChannelEntry() {
        let app = launch()
        let add = control("Добавить канал", in: app)
        capture("Welcome")
        add.tap()
        let field = control("Логин канала", in: app)
        field.tap()
        field.typeText("twitch.tv/twitchdev")
        capture("Add channel")
        app.buttons["Добавить"].firstMatch.tap()
        _ = control("#twitchdev", in: app)
        _ = control("Войти через Twitch, чтобы писать", in: app)
        capture("Guest chat")
    }

    func testAppearanceNavigation() {
        let app = launch()
        control("Настройки", in: app).tap()
        let appearance = control("Сообщения и внешний вид", in: app)
        capture("Settings")
        appearance.tap()
        _ = control("AMOLED", in: app)
        _ = control("Пример чата", in: app)
        capture("Appearance")
        control("Назад", in: app).tap()
        control("Закрыть", in: app).tap()
        _ = control("Откройте чат Twitch", in: app)
    }

    func testLargeTextAndTheme() {
        let app = launch(fontScale: "130")
        control("Настройки", in: app).tap()
        control("Сообщения и внешний вид", in: app).tap()
        control("Светлая", in: app).tap()
        _ = control("130%", in: app)
        capture("Large light appearance")
        control("Тёмная", in: app).tap()
    }

    func testSwipeBetweenChannelsWithoutTabBar() {
        let app = launch(channels: "twitchdev|twitch")
        _ = control("#twitchdev", in: app)
        let second = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label == %@", "#twitch")).firstMatch
        XCTAssertFalse(second.exists)
        capture("Two channels")
        app.swipeLeft()
        XCTAssertTrue(second.waitForExistence(timeout: 10))
        XCTAssertFalse(app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@", "#twitchdev")).firstMatch.exists)
        app.swipeRight()
        _ = control("#twitchdev", in: app)
    }

    func testEmbeddedPrivacyPolicy() {
        let app = launch()
        control("Настройки", in: app).tap()
        _ = control("Сообщения и внешний вид", in: app)
        app.swipeUp()
        control("О приложении", in: app).tap()
        _ = control("GitHub", in: app)
        let policy = control("Политика конфиденциальности", in: app)
        capture("About")
        if !policy.isHittable { app.swipeUp(velocity: .slow) }
        policy.tap()
        _ = control("contact@godive.dev", in: app)
        capture("Privacy")
    }
}
