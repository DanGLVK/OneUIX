import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.soclear.oneuix"
    ndkVersion = "30.0.16248370"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = providers.gradleProperty("oneuix.applicationId").get()
        minSdk = 33
        targetSdk = 37
        versionCode = 15
        versionName = "1.13.0"

        ndk {
            // ABI过滤，只加载 arm 架构 64 位动态链接库
            abiFilters.add("arm64-v8a")
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val keystorePropertiesFile = rootProject.file("keystore.properties")
    val keystoreProperties = Properties()
    if (keystorePropertiesFile.exists()) {
        keystoreProperties.load(FileInputStream(keystorePropertiesFile))
    }
    val hasKeystore = keystorePropertiesFile.exists()

    signingConfigs {
        if (hasKeystore) {
            create("release") {
                storeFile = file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        debug {
            if (hasKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        release {
            if (hasKeystore) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                signingConfig = signingConfigs.getByName("debug")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_25
        targetCompatibility = JavaVersion.VERSION_25
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        generateLocaleConfig = true
        localeFilters += listOf("en", "pt-rBR", "zh", "fr", "ru", "ko")
        // 用于添加模块资源到宿主。
        // 默认情况下，所有安卓应用的资源 ID 都是以 0x7f 开头
        // 为防止冲突，自定义资源 ID 前缀（--package-id），避开 0x7f 防止冲突
        additionalParameters += listOf(
            "--allow-reserved-package-id",
            "--package-id",
            "0x55"
        )
    }
}

dependencies {
    implementation(project(":common"))
    // Hooks are loaded by Xposed, not called by the settings UI.
    runtimeOnly(project(":hook"))

    // R8 needs the host-provided types when shrinking the final APK.
    compileOnly(libs.libxposed.api)
    compileOnly(project(":stub"))
    implementation(libs.libxposed.service)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.material)
    implementation(libs.androidx.compose.foundation)

    implementation(libs.adaptive)
    implementation(libs.adaptive.layout)
    implementation(libs.adaptive.navigation)
    implementation(libs.datastore)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

// Enforces docs/ui-guidelines.md: every settings pane uses OneUI layout and
// every settings row lives inside a OneUICard (directly, or via OneUISection /
// OneUIPackagePane). Fails preBuild so new panes cannot drift.
tasks.register("verifyOneUISettingsUi") {
    group = "verification"
    description = "Checks that settings panes use OneUICard/OneUISection/OneUIPackagePane."
    val uiDir = layout.projectDirectory.dir("src/main/java/io/github/soclear/oneuix/ui/category")
    inputs.dir(uiDir)
    outputs.upToDateWhen { false }
    doLast {
        val itemCall = Regex("""\b(SwitchItem|SelectItem|SimOperatorItem|ForceStopApp|ChargingLimitItem|ListItem)\s*\(""")
        val cardToken = Regex("""\b(OneUICard|OneUISection|OneUIPackagePane|Surface)\b""")
        val violations = mutableListOf<String>()
        val files = uiDir.asFile.listFiles { f -> f.isFile && f.name.endsWith(".kt") } ?: emptyArray()
        for (file in files.sortedBy { it.name }) {
            val isPane = file.name.startsWith("DetailPane") || file.name.startsWith("ExtraPane") || file.name == "ListPaneCategory.kt"
            if (!isPane) continue
            var text = file.readText()
            if (file.name.startsWith("DetailPane") && !text.contains("OneUILayout(") && !text.contains("OneUIPackagePane(")) {
                violations += "${file.name}: DetailPane must use OneUILayout or OneUIPackagePane"
            }
            if (Regex("""(?<!OneUI)\bPackagePane\(""").containsMatchIn(text)) {
                violations += "${file.name}: PackagePane is removed; use OneUIPackagePane or OneUICard"
            }
            // Row-rendering helper composables marked @SettingsRow are hosted by a card at the call site.
            var scanText = text
            for (m in Regex("@SettingsRow").findAll(text)) {
                val funIdx = text.indexOf("fun ", m.range.last + 1)
                if (funIdx < 0) continue
                val parenStart = text.indexOf('(', funIdx)
                if (parenStart < 0) continue
                var depth = 0
                var j = parenStart
                while (j < text.length) {
                    if (text[j] == '(') depth++
                    else if (text[j] == ')') { depth--; if (depth == 0) break }
                    j++
                }
                val braceStart = text.indexOf('{', j)
                if (braceStart < 0) continue
                depth = 0
                var k = braceStart
                while (k < text.length) {
                    if (text[k] == '{') depth++
                    else if (text[k] == '}') { depth--; if (depth == 0) break }
                    k++
                }
                if (k >= text.length) continue
                val chars = scanText.toCharArray()
                for (idx in braceStart..k) if (chars[idx] != '\n') chars[idx] = ' '
                scanText = String(chars)
            }
            text = scanText
            // Find the `{` that opens each card wrapper's trailing lambda.
            val cardOpens = mutableSetOf<Int>()
            for (m in cardToken.findAll(text)) {
                var i = m.range.last + 1
                while (i < text.length && text[i].isWhitespace()) i++
                if (i < text.length && text[i] == '(') {
                    var depth = 0
                    var j = i
                    while (j < text.length) {
                        if (text[j] == '(') depth++
                        else if (text[j] == ')') {
                            depth--
                            if (depth == 0) break
                        }
                        j++
                    }
                    i = j + 1
                    while (i < text.length && text[i].isWhitespace()) i++
                }
                if (i < text.length && text[i] == '{') cardOpens += i
            }
            val stack = ArrayDeque<Boolean>()
            var i = 0
            var line = 1
            while (i < text.length) {
                val c = text[i]
                if (c == '\n') { line++; i++; continue }
                if (c == '/' && i + 1 < text.length && text[i + 1] == '/') {
                    while (i < text.length && text[i] != '\n') i++
                    continue
                }
                if (c == '/' && i + 1 < text.length && text[i + 1] == '*') {
                    i += 2
                    while (i + 1 < text.length && !(text[i] == '*' && text[i + 1] == '/')) {
                        if (text[i] == '\n') line++
                        i++
                    }
                    i += 2
                    continue
                }
                if (c == '"') {
                    val triple = text.startsWith("\"\"\"", i)
                    i += if (triple) 3 else 1
                    while (i < text.length) {
                        if (text[i] == '\n') line++
                        if (!triple && text[i] == '\\') { i += 2; continue }
                        if (triple && text.startsWith("\"\"\"", i)) { i += 3; break }
                        if (!triple && text[i] == '"') { i++; break }
                        i++
                    }
                    continue
                }
                if (c == '\'') {
                    i++
                    while (i < text.length && text[i] != '\'') {
                        if (text[i] == '\\') i++
                        i++
                    }
                    i++
                    continue
                }
                if (c == '{') { stack.addLast(i in cardOpens); i++; continue }
                if (c == '}') { if (stack.isNotEmpty()) stack.removeLast(); i++; continue }
                val m = itemCall.matchAt(text, i)
                if (m != null && (i == 0 || !(text[i - 1].isLetterOrDigit() || text[i - 1] == '_'))) {
                    if (!stack.contains(true)) {
                        violations += "${file.name}:$line: ${m.groupValues[1]} is outside OneUICard/OneUISection/OneUIPackagePane"
                    }
                }
                i++
            }
        }
        if (violations.isNotEmpty()) {
            throw GradleException(
                "OneUI settings UI rule violated (docs/ui-guidelines.md):\n" + violations.joinToString("\n")
            )
        }
    }
}

tasks.named("preBuild") {
    dependsOn("verifyOneUISettingsUi")
}
