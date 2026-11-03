import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.techfix.app"
    compileSdk = 35

    // Retain Fixora's reference source in the repository, but compile and ship
    // only the Fixi REST client and its shared Compose design system.

    defaultConfig {
        applicationId = "mx.serviciosdigitalesmx.fixi"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "4.0.0"

        val fixiApiBaseUrl = providers.gradleProperty("FIXI4V_API_BASE_URL")
            .orElse("https://fixi-monolith-web.vercel.app/api/v1/")
            .get()
        buildConfigField("String", "FIXI4V_API_BASE_URL", "\"$fixiApiBaseUrl\"")

    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

tasks.withType<KotlinCompile>().configureEach {
    when (name) {
        "compileDebugKotlin", "compileReleaseKotlin" -> exclude(
            "com/techfix/app/core/data/**",
            "com/techfix/app/core/navigation/**",
            "com/techfix/app/core/util/**",
            "com/techfix/app/domain/**",
            "com/techfix/app/ui/**",
            "com/techfix/app/FixoraApp.kt",
        )
        "compileDebugUnitTestKotlin", "compileReleaseUnitTestKotlin" -> exclude(
            "com/techfix/app/auth/**",
            "com/techfix/app/core/**",
            "com/techfix/app/data/**",
            "com/techfix/app/domain/**",
            "com/techfix/app/ui/**",
        )
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.androidx.security.crypto)

    testImplementation(libs.junit)
}
