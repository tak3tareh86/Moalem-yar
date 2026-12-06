plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.kapt")
}

android {
    namespace = "com.moalemyar.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.moalemyar.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures { compose = true }
    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("com.jakewharton.threetenabp:threetenabp:1.4.8")
    debugImplementation("androidx.compose.ui:ui-tooling")
}


// Keep every Material icon on the shared glossy 3D renderer. This source guard
// makes a future direct Material3 Icon(...) call fail during preBuild.
val verifyUnified3DIcons by tasks.registering {
    val sourceRoot = layout.projectDirectory.dir("src/main/java")
    inputs.dir(sourceRoot)
    doLast {
        val directIconCall = Regex("""(?<!Teacher)\bIcon\s*\(""")
        val violations = fileTree(sourceRoot).matching { include("**/*.kt") }
            .filter { it.name != "TeacherIcon.kt" }
            .files.flatMap { source ->
                source.readLines().mapIndexedNotNull { index, line ->
                    if (directIconCall.containsMatchIn(line)) "${source.relativeTo(projectDir)}:${index + 1}" else null
                }
            }
        if (violations.isNotEmpty()) {
            throw GradleException(
                "Use TeacherIcon(...) for every app icon; direct Icon(...) calls found at: ${violations.joinToString()}"
            )
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(verifyUnified3DIcons)
}
