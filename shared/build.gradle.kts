import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
}

// Q9. What is Kotlin Multiplatform?
// In practice: ONE Gradle module, several targets. The same Kotlin becomes an Android library (AAR) and an iOS
// framework called "Shared" that Xcode links like any other framework.
kotlin {
    androidTarget {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    listOf(iosX64(), iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    // Q10. What are commonMain, androidMain and iosMain?
    // In practice: each source set has its OWN dependencies, so a mistake (an Android library in common code) fails
    // the build instead of failing on a user's iPhone.
    sourceSets {
        // Runs on every target. Only multiplatform libraries are allowed here.
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            api(libs.koin.core)
            api(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.json)
            implementation(libs.ktor.client.logging)
        }
        // Android SDK world: Context, Fused Location, OkHttp.
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.koin.android)
            implementation(libs.androidx.core.ktx)
            implementation(libs.play.services.location)
            implementation(libs.kotlinx.coroutines.play.services)
        }
        // Apple world: CoreLocation, NSUserDefaults, NSURLSession (Darwin engine).
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        // Q24. Shared tests: written once, run on the JVM and on the iOS simulator.
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }
}

android {
    namespace = "com.gayatripatel.accountdashboard.shared"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions { unitTests.isReturnDefaultValues = true }
}
