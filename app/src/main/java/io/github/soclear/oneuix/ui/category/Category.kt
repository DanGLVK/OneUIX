package io.github.soclear.oneuix.ui.category

import io.github.soclear.oneuix.BuildConfig
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.data.Package

enum class CategoryType(val labelRes: Int) {
    System(R.string.category_system),
    App(R.string.category_apps),
    Technical(R.string.category_technical)
}

enum class Category(val packageName: String, val labelRes: Int, val type: CategoryType) {
    Android(Package.ANDROID, R.string.android_system, CategoryType.System),
    Settings(Package.SETTINGS, R.string.settings_app, CategoryType.System),
    SystemUI(Package.SYSTEMUI, R.string.system_ui, CategoryType.System),
    Call(Package.DIALER, R.string.call_settings, CategoryType.App),
    Camera(Package.CAMERA, R.string.camera_settings, CategoryType.App),
    Other(BuildConfig.APPLICATION_ID, R.string.other_features, CategoryType.App),
    Hooks(BuildConfig.APPLICATION_ID, R.string.hooks, CategoryType.Technical);
}
