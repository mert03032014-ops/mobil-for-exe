plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.github.takahirom.roborazzi")
}

android {
    // Winlator's sources live in third_party/winlator-app and reference com.winlator.R,
    // so the resource namespace is theirs while the installed app id stays ours.
    namespace = "com.winlator"
    ndkVersion = "24.0.8215888"
    compileSdk = 35
    defaultConfig {
        applicationId = "io.github.mobilforexe"
        minSdk = 26
        // Must stay 28: from API 29 Android forbids executing binaries from app storage,
        // which is how Box64 and Wine run. This means sideload/APK distribution, not Play Store.
        targetSdk = 28
        ndk { abiFilters += "arm64-v8a" }
        versionCode = 1
        versionName = "0.1"
    }
    buildFeatures { compose = true }

    val upstream = rootProject.file("third_party/winlator-app/app/src/main")
    sourceSets["main"].apply {
        java.srcDir(File(upstream, "java"))
        res.srcDir(File(upstream, "res"))
        assets.srcDir(File(upstream, "assets"))
        jniLibs.srcDir(File(upstream, "jniLibs"))
    }
    externalNativeBuild {
        cmake {
            version = "3.22.1"
            path = File(upstream, "cpp/CMakeLists.txt")
        }
    }
    lint { checkReleaseBuilds = false; abortOnError = false }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests { isIncludeAndroidResources = true } }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Winlator engine dependencies (same versions as upstream).
    implementation("androidx.appcompat:appcompat:1.4.0")
    implementation("androidx.preference:preference:1.2.1")
    implementation("com.google.android.material:material:1.4.0")
    implementation("com.github.luben:zstd-jni:1.5.2-3@aar")
    implementation("org.tukaani:xz:1.12")
    implementation("org.apache.commons:commons-compress:1.28.0")
    implementation("androidx.lifecycle:lifecycle-process:2.5.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation(bom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.39.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.39.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// Robolectric fetches its Android runtime jar itself; resolve it through Gradle instead so it
// uses the same repositories and proxy settings, then run Robolectric offline against it.
val robolectricRuntime: Configuration by configurations.creating
dependencies { robolectricRuntime("org.robolectric:android-all-instrumented:15-robolectric-12650502-i7") }
val robolectricDir = layout.buildDirectory.dir("robolectric-jars")
val copyRobolectricRuntime by tasks.registering(Copy::class) {
    from(robolectricRuntime)
    into(robolectricDir)
}
tasks.withType<Test>().configureEach {
    dependsOn(copyRobolectricRuntime)
    systemProperty("robolectric.offline", "true")
    systemProperty("robolectric.dependency.dir", robolectricDir.get().asFile.absolutePath)
}
