package io.github.soclear.oneuix.ui.category

import io.github.soclear.oneuix.BuildConfig
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.common.Package

enum class CategoryType(val labelRes: Int) {
    System(R.string.category_system),
    App(R.string.category_apps),
    Technical(R.string.category_technical)
}

enum class Category(val packageName: String, val type: CategoryType) {
    Android(Package.ANDROID, CategoryType.System),
    Bluetooth(Package.BLUETOOTH, CategoryType.System),
    SystemUI(Package.SYSTEMUI, CategoryType.System),
    Settings(Package.SETTINGS, CategoryType.System),
    Bixby(Package.BIXBY_AGENT, CategoryType.App),
    Call(Package.DIALER, CategoryType.App),
    Camera(Package.CAMERA, CategoryType.App),
    Browser(Package.BROWSER, CategoryType.App),
    Calendar(Package.CALENDAR, CategoryType.App),
    DualApp(Package.DUAL_APP, CategoryType.App),
    Gallery(Package.GALLERY, CategoryType.App),
    GalaxyStore(Package.STORE, CategoryType.App),
    Health(Package.HEALTH, CategoryType.App),
    HealthMonitor(Package.HEALTH_MONITOR, CategoryType.App),
    Launcher(Package.LAUNCHER, CategoryType.App),
    Messaging(Package.MESSAGING, CategoryType.App),
    MyFiles(Package.MY_FILES, CategoryType.App),
    NFC(Package.NFC, CategoryType.App),
    Notes(Package.NOTES, CategoryType.App),
    PhotoRetouching(Package.PHOTO_RETOUCHING, CategoryType.App),
    SketchBook(Package.SKETCH_BOOK, CategoryType.App),
    SPen(Package.TRANSLATION, CategoryType.App),
    ThemeCenter(Package.THEME_CENTER, CategoryType.App),
    ThemeStore(Package.THEME_STORE, CategoryType.App),
    Video(Package.VIDEO, CategoryType.App),
    WatchManager(Package.WATCH_MANAGER, CategoryType.App),
    Weather(Package.WEATHER, CategoryType.App),
    Other("", CategoryType.App),
    Hooks(BuildConfig.APPLICATION_ID, CategoryType.Technical);
}
