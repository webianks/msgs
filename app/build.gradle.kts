plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.paparazzi)
}

android {
    namespace = "com.webianks.msgs"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.webianks.hatkemessenger"
        minSdk = 29
        targetSdk = 37
        versionCode = 3
        versionName = "3.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}


dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}

// README screenshots: renders ReadmeScreenshots (unit tests, Paparazzi) and copies them into screens/.
// Run ./gradlew :app:updateReadmeScreenshots
tasks.register<Copy>("updateReadmeScreenshots") {
    dependsOn("recordPaparazziDebug")
    from(layout.projectDirectory.dir("src/test/snapshots/images"))
    include("*ReadmeScreenshots_*.png")
    rename(".*ReadmeScreenshots_(.*)\\.png", "$1.png")
    into(rootProject.layout.projectDirectory.dir("screens"))
}
