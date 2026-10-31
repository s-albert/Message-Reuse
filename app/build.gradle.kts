plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "at.salbert.messagereuse"
    compileSdk = 36
    defaultConfig {
        applicationId = "at.salbert.MessageReuse"
        minSdk = 21
        targetSdk = 36
        versionCode = 200103
        versionName = "3.0.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures { buildConfig = true }
}
dependencies {
    implementation("androidx.recyclerview:recyclerview:1.1.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21) }
}
