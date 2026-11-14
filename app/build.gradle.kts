import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val releaseKeystorePath = providers.environmentVariable("FIXI_RELEASE_KEYSTORE_FILE").orElse("")
val releaseStorePassword = providers.environmentVariable("FIXI_RELEASE_STORE_PASSWORD").orElse("")
val releaseKeyAlias = providers.environmentVariable("FIXI_RELEASE_KEY_ALIAS").orElse("")
val releaseKeyPassword = providers.environmentVariable("FIXI_RELEASE_KEY_PASSWORD").orElse("")
val releaseSigningConfigured = listOf(
    releaseKeystorePath.get(),
    releaseStorePassword.get(),
    releaseKeyAlias.get(),
    releaseKeyPassword.get(),
).all(String::isNotBlank)
val productionQaEnabled = providers.gradleProperty("FIXI_PRODUCTION_QA").orNull == "true"

android {
    namespace = "com.techfix.app"
    compileSdk = 35
    testBuildType = if (productionQaEnabled) "productionQa" else "integration"

    // Retain Fixora's reference source in the repository, but compile and ship
    // only the Fixi REST client and its shared Compose design system.

    defaultConfig {
        applicationId = "mx.serviciosdigitalesmx.fixi"
        minSdk = 26
        targetSdk = 35
        versionCode = 8
        versionName = "5.0.2"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "FIXI4V_API_BASE_URL", "\"\"")

    }

    signingConfigs {
        create("fixiRelease") {
            if (releaseSigningConfigured) {
                storeFile = file(releaseKeystorePath.get())
                storePassword = releaseStorePassword.get()
                keyAlias = releaseKeyAlias.get()
                keyPassword = releaseKeyPassword.get()
            }
        }
    }

    buildTypes {
        debug {
            // Safe emulator development target. Production is never the debug fallback.
            buildConfigField(
                "String",
                "FIXI4V_API_BASE_URL",
                "\"${providers.gradleProperty("FIXI4V_API_BASE_URL").orElse(providers.environmentVariable("FIXI4V_API_BASE_URL")).orElse("http://10.0.2.2:8080/api/v1/").get()}\"",
            )
        }
        create("integration") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".integration"
            versionNameSuffix = "-integration"
            isDebuggable = true
            matchingFallbacks += listOf("debug")
            buildConfigField(
                "String",
                "FIXI4V_API_BASE_URL",
                "\"${providers.gradleProperty("FIXI4V_INTEGRATION_API_BASE_URL").orElse(providers.environmentVariable("FIXI4V_INTEGRATION_API_BASE_URL")).orElse("http://10.0.2.2:8080/api/v1/").get()}\"",
            )
        }
        if (productionQaEnabled) create("productionQa") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".productionqa"
            versionNameSuffix = "-production-qa"
            matchingFallbacks += listOf("debug")
            buildConfigField("String", "FIXI4V_API_BASE_URL", "\"https://api-fixi.serviciosdigitalesmx.online/fixi4/api/v1/\"")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("fixiRelease")
            buildConfigField(
                "String",
                "FIXI4V_API_BASE_URL",
                "\"${providers.gradleProperty("FIXI4V_PRODUCTION_API_BASE_URL").orElse(providers.environmentVariable("FIXI4V_PRODUCTION_API_BASE_URL")).orElse("https://api-fixi.serviciosdigitalesmx.online/fixi4/api/v1/").get()}\"",
            )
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

    testOptions { animationsDisabled = true }
}

val verifyReleaseSigning = tasks.register("verifyReleaseSigning") {
    group = "verification"
    description = "Requires a release signing key before producing an installable APK."
    doLast {
        require(releaseSigningConfigured) {
            "Release APK signing requires FIXI_RELEASE_KEYSTORE_FILE, FIXI_RELEASE_STORE_PASSWORD, FIXI_RELEASE_KEY_ALIAS, and FIXI_RELEASE_KEY_PASSWORD."
        }
        require(file(releaseKeystorePath.get()).isFile) {
            "The configured Fixi release keystore does not exist."
        }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(verifyReleaseSigning)
}

androidComponents.onVariants { variant ->
    val buildType = variant.buildType
    val target = when (buildType) {
        "productionQa" -> "https://api-fixi.serviciosdigitalesmx.online/fixi4/api/v1/"
        "debug" -> providers.gradleProperty("FIXI4V_API_BASE_URL").orElse(providers.environmentVariable("FIXI4V_API_BASE_URL")).orElse("http://10.0.2.2:8080/api/v1/").get()
        "integration" -> providers.gradleProperty("FIXI4V_INTEGRATION_API_BASE_URL").orElse(providers.environmentVariable("FIXI4V_INTEGRATION_API_BASE_URL")).orElse("http://10.0.2.2:8080/api/v1/").get()
        else -> providers.gradleProperty("FIXI4V_PRODUCTION_API_BASE_URL").orElse(providers.environmentVariable("FIXI4V_PRODUCTION_API_BASE_URL")).orElse("https://api-fixi.serviciosdigitalesmx.online/fixi4/api/v1/").get()
    }
    val verifyTarget = tasks.register("verify${variant.name.replaceFirstChar(Char::uppercase)}ApiTarget") {
        group = "verification"
        description = "Validates the API host used by the ${variant.name} variant."
        doLast {
            val uri = runCatching { URI(target) }.getOrElse {
                throw GradleException("${variant.name} requires a valid FIXI4V API base URL.", it)
            }
            val host = uri.host?.lowercase().orEmpty()
            require(uri.isAbsolute && uri.path.endsWith("/api/v1/")) {
                "${variant.name} API URL must be absolute and end in /api/v1/."
            }
            val productionHosts = setOf("fixi-monolith-web.vercel.app", "api-fixi.serviciosdigitalesmx.online")
            if (buildType == "productionQa") {
                require(productionQaEnabled && uri.scheme == "https" && host == "api-fixi.serviciosdigitalesmx.online") { "Production QA requires explicit opt-in and the verified API host." }
            } else if (buildType != "release") {
                require(host !in productionHosts) { "Non-production ${variant.name} variant cannot target a production Fixi host." }
                require(uri.scheme == "https" || (host in setOf("10.0.2.2", "127.0.0.1", "localhost") && buildType in setOf("debug", "integration"))) {
                    "Non-production API URL must use HTTPS unless it targets the local emulator/loopback API."
                }
            } else {
                require(uri.scheme == "https") { "Production release API URL must use HTTPS." }
            }
        }
    }
    val preBuildTask = "pre${variant.name.replaceFirstChar(Char::uppercase)}Build"
    tasks.matching { it.name == preBuildTask }.configureEach { dependsOn(verifyTarget) }
}

tasks.withType<KotlinCompile>().configureEach {
    when (name) {
        "compileDebugKotlin", "compileIntegrationKotlin", "compileReleaseKotlin", "compileProductionQaKotlin" -> exclude(
            "com/techfix/app/core/data/**",
            "com/techfix/app/core/navigation/**",
            "com/techfix/app/core/util/**",
            "com/techfix/app/domain/**",
            "com/techfix/app/ui/**",
            "com/techfix/app/FixoraApp.kt",
        )
        "compileDebugUnitTestKotlin", "compileIntegrationUnitTestKotlin", "compileReleaseUnitTestKotlin", "compileProductionQaUnitTestKotlin" -> exclude(
            "com/techfix/app/auth/**",
            "com/techfix/app/core/**",
            "com/techfix/app/data/**",
            "com/techfix/app/domain/**",
            "com/techfix/app/ui/**",
        )
        "compileIntegrationAndroidTestKotlin", "compileProductionQaAndroidTestKotlin" -> exclude(
            "com/techfix/app/auth/**",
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
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
