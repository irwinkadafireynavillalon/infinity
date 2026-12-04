// Root build.gradle.kts for KDFStudio
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("com.android.tools.build:gradle:8.5.0")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.0.20")
        classpath("com.google.dagger:hilt-android-gradle-plugin:2.51")
        classpath("com.google.gms:google-services:4.4.2")
        // Vertex AI / Gemini API client
        classpath("com.google.cloud:google-cloud-aiplatform:3.11.0")
    }
}

// Apply to all subprojects if needed
allprojects {
    repositories {
        google()
        mavenCentral()
    }
}
