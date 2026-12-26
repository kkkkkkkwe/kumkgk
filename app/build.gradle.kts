plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ru.kumgk.schedule"
    compileSdk = 34

    defaultConfig {
        applicationId = "ru.kumgk.schedule.next"
        minSdk = 26
        targetSdk = 34
        versionCode = 8
        versionName = "2.5.1"
    }

    // Stable release keys are provisioned privately; do not generate or commit a new key in CI.
    val releaseSigning = listOf("KGK_KEYSTORE_FILE", "KGK_KEYSTORE_PASSWORD", "KGK_KEY_ALIAS", "KGK_KEY_PASSWORD")
        .associateWith { System.getenv(it)?.takeIf(String::isNotBlank) }
    require(releaseSigning.values.all { it == null } || releaseSigning.values.none { it == null }) {
        "Configure all four KGK signing variables together"
    }
    if (releaseSigning.values.none { it == null }) {
        signingConfigs {
            create("kgkStable") {
                storeFile = file(releaseSigning.getValue("KGK_KEYSTORE_FILE")!!)
                storePassword = releaseSigning.getValue("KGK_KEYSTORE_PASSWORD")
                keyAlias = releaseSigning.getValue("KGK_KEY_ALIAS")
                keyPassword = releaseSigning.getValue("KGK_KEY_PASSWORD")
            }
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("kgkStable")
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303") // Real JSON behavior for JVM snapshot unit tests
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("org.jsoup:jsoup:1.17.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
