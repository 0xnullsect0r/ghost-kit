plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("io.github.takahirom.roborazzi")
}

// Set by CI from the release tag (v1.2.3 -> 1.2.3, code 10203).
val appVersion = System.getenv("GHOSTKIT_VERSION") ?: "0.1.0"
val appVersionCode = (System.getenv("GHOSTKIT_VERSION_CODE") ?: "1").toInt()
// The release key comes from the environment (the same key as Blindspot, PLAN §4); without it, the debug key.
val keystore = System.getenv("ANDROID_KEYSTORE_FILE")?.takeIf { it.isNotEmpty() }
// OpenStreetMap submission (docs/spec/osm.md): the OAuth 2 client id registered on openstreetmap.org (public client,
// no secret). From the environment or gradle.properties (`ghostkit.osmClientId`); empty means the feature shows as
// unavailable. `ghostkit.osmWeb` / `ghostkit.osmApi` point a test build at the dev server.
fun osmProp(env: String, prop: String, default: String) =
    System.getenv(env)?.takeIf { it.isNotEmpty() } ?: (findProperty(prop) as String?)?.takeIf { it.isNotEmpty() } ?: default
val osmClientId = osmProp("OSM_CLIENT_ID", "ghostkit.osmClientId", "")
val osmWeb = osmProp("OSM_WEB", "ghostkit.osmWeb", "https://www.openstreetmap.org")
val osmApi = osmProp("OSM_API", "ghostkit.osmApi", "https://api.openstreetmap.org")

android {
    namespace = "dev.nullsect0r.ghostkit"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.nullsect0r.ghostkit"
        minSdk = 29
        targetSdk = 36
        versionCode = appVersionCode
        // Phones (arm64, older arm) and the x86_64 emulator; 32-bit x86 has no Android 10+ phones worth shipping for.
        ndk { abiFilters += setOf("arm64-v8a", "armeabi-v7a", "x86_64") }
        versionName = appVersion
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "REPO", "\"0xnullsect0r/ghost-kit\"")
        buildConfigField("String", "SITE", "\"https://ghostkit.aricummings.com\"")
        buildConfigField("String", "OSM_CLIENT_ID", "\"$osmClientId\"")
        buildConfigField("String", "OSM_WEB", "\"$osmWeb\"")
        buildConfigField("String", "OSM_API", "\"$osmApi\"")
    }

    // Where the app is installed from (PLAN §1, same as Blindspot):
    //   github: the APK on GitHub releases, with the in-app self-updater. No Google libraries at all (CI checks).
    //   play:   the Google Play bundle. Google libraries only where the plan allows them (Wear Data Layer).
    flavorDimensions += "store"
    productFlavors {
        create("github") { dimension = "store"; buildConfigField("String", "STORE", "\"github\"") }
        create("play") { dimension = "store"; buildConfigField("String", "STORE", "\"play\"") }
        // F-Droid builds from source and updates the app itself: no self-updater, no install permission, no Google.
        create("fdroid") { dimension = "store"; buildConfigField("String", "STORE", "\"fdroid\"") }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
    }

    signingConfigs {
        if (keystore != null) {
            create("release") {
                storeFile = file(keystore)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (keystore != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    // GitHub releases: one APK per ABI plus a universal one (MapLibre and SQLCipher are native); Play splits by itself.
    splits {
        abi {
            isEnable = gradle.startParameter.taskNames.let { t -> t.any { it.contains("Github", true) && it.contains("Release", true) } && t.none { it.contains("bundle", true) } }
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }

    packaging {
        resources.excludes += setOf("META-INF/versions/9/OSGI-INF/MANIFEST.MF", "META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Screenshot tests of the designed states (PLAN §10), JVM-only (Robolectric). Recorded PNGs are committed here:
//   record: ./gradlew :app:recordRoborazziGithubDebug    verify: ./gradlew :app:verifyRoborazziGithubDebug
roborazzi { outputDir.set(layout.projectDirectory.dir("src/test/screenshots")) }

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core"))
    implementation(project(":scan"))
    implementation(project(":data"))
    implementation(project(":guides"))
    implementation(project(":sources-radar"))
    implementation(project(":sources-esp32"))
    val bom = platform("androidx.compose:compose-bom:2025.12.00")
    implementation(bom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.navigation:navigation-compose:2.9.5")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.lifecycle:lifecycle-service:2.9.4")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    // MapLibre Native (BSD-2): the offline map from Blindspot's PMTiles packs. No Google services.
    implementation("org.maplibre.gl:android-sdk:13.8.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // Custom Tabs for the OpenStreetMap sign-in (AndroidX, Apache-2.0; opens the user's browser, no Google services).
    implementation("androidx.browser:browser:1.10.0")
    // Pack manifest signatures (Ed25519), as Blindspot verifies them.
    implementation("org.bouncycastle:bcprov-jdk18on:1.87")
    // Markdown for the offline guides (BSD-2).
    implementation("org.commonmark:commonmark:0.24.0")
    implementation("org.commonmark:commonmark-ext-gfm-tables:0.24.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    // Optional app lock (PLAN §7): the system's BiometricPrompt (AndroidX, Apache-2.0; no Google services) on a FragmentActivity.
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.8.9")
    // QR codes for sharing pins (Apache-2.0, pure Java, encoder only; no Google services).
    implementation("com.google.zxing:core:3.5.3")

    // The watch link, Play build only (PLAN §4: Google services only in the play flavour and the wear module).
    "playImplementation"("com.google.android.gms:play-services-wearable:20.0.1")
    // Android Auto POI app (play build; AndroidX, no Google services). Guava for the car library's futures.
    "playImplementation"("androidx.car.app:app:1.7.0")
    "testPlayImplementation"("androidx.car.app:app-testing:1.7.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation(kotlin("test"))
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("org.robolectric:robolectric:4.16")
    testImplementation("androidx.test:core-ktx:1.7.0")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    val roborazzi = "1.82.0"
    testImplementation("io.github.takahirom.roborazzi:roborazzi:$roborazzi")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:$roborazzi")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-accessibility-check:$roborazzi")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
