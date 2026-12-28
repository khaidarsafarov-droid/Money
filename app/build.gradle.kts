import java.util.Properties

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) {
        file.inputStream().use { load(it) }
    }
}

fun resolveAdConfig(envKey: String, gradlePropKey: String, defaultValue: String): String =
    providers.environmentVariable(envKey).orNull?.takeIf { it.isNotBlank() }
        ?: providers.gradleProperty(gradlePropKey).orNull?.takeIf { it.isNotBlank() }
        ?: providers.gradleProperty(envKey).orNull?.takeIf { it.isNotBlank() }
        ?: localProperties.getProperty(gradlePropKey)?.takeIf { it.isNotBlank() }
        ?: localProperties.getProperty(envKey)?.takeIf { it.isNotBlank() }
        ?: defaultValue

// Official Google / Yandex test & demo ad IDs. Used by Debug builds so developer
// testing never generates real ad traffic (which can trigger invalid-traffic bans).
val testAdMobAppId = "ca-app-pub-3940256099942544~3347511713"
val testAdMobBannerId = "ca-app-pub-3940256099942544/6300978111"
val testAdMobInterstitialId = "ca-app-pub-3940256099942544/1033173712"
val demoYandexBannerId = "demo-banner-yandex"
val demoYandexInterstitialId = "demo-interstitial-yandex"

// Verified production ad IDs for Daftar Android (com.finhome.money). Used by Release builds.
val prodAdMobAppId = "ca-app-pub-6297975421599032~9539771910"
val prodAdMobBannerId = "ca-app-pub-6297975421599032/3027380638"
val prodAdMobInterstitialId = "ca-app-pub-6297975421599032/2333246064"
val prodYandexBannerId = "R-M-20757539-1"
val prodYandexInterstitialId = "R-M-20757539-2"

// Each ID can still be overridden explicitly via env var, Gradle property, or local.properties.
val debugAdMobAppId = resolveAdConfig("ADMOB_APP_ID", "money.admobAppId", testAdMobAppId)
val debugAdMobBannerId = resolveAdConfig("ADMOB_BANNER_ID", "money.admobBannerId", testAdMobBannerId)
val debugAdMobInterstitialId = resolveAdConfig("ADMOB_INTERSTITIAL_ID", "money.admobInterstitialId", testAdMobInterstitialId)
val debugYandexBannerId = resolveAdConfig("YANDEX_BANNER_ID", "money.yandexBannerId", demoYandexBannerId)
val debugYandexInterstitialId = resolveAdConfig("YANDEX_INTERSTITIAL_ID", "money.yandexInterstitialId", demoYandexInterstitialId)

val releaseAdMobAppId = resolveAdConfig("ADMOB_APP_ID", "money.admobAppId", prodAdMobAppId)
val releaseAdMobBannerId = resolveAdConfig("ADMOB_BANNER_ID", "money.admobBannerId", prodAdMobBannerId)
val releaseAdMobInterstitialId = resolveAdConfig("ADMOB_INTERSTITIAL_ID", "money.admobInterstitialId", prodAdMobInterstitialId)
val releaseYandexBannerId = resolveAdConfig("YANDEX_BANNER_ID", "money.yandexBannerId", prodYandexBannerId)
val releaseYandexInterstitialId = resolveAdConfig("YANDEX_INTERSTITIAL_ID", "money.yandexInterstitialId", prodYandexInterstitialId)

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val releaseStoreFile = providers.environmentVariable("MONEY_RELEASE_STORE_FILE").orNull
val releaseStorePassword = providers.environmentVariable("MONEY_RELEASE_STORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("MONEY_RELEASE_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("MONEY_RELEASE_KEY_PASSWORD").orNull
val releaseSigningValues = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
)
val hasReleaseSigning = releaseSigningValues.all { !it.isNullOrBlank() }
val hasAnyReleaseSigning = releaseSigningValues.any { !it.isNullOrBlank() }

check(!hasAnyReleaseSigning || hasReleaseSigning) {
    "Release signing requires all MONEY_RELEASE_* environment variables"
}

val devLicensePublicKeyHex =
    "ec5491fcc2fdb681b4127bb5f208d252b2b55f299c1293489c292da1b6f2e5d4"
val licensePublicKey = providers.environmentVariable("MONEY_LICENSE_PUBLIC_KEY").orNull
    ?: providers.gradleProperty("money.licensePublicKey").orNull
    ?: providers.gradleProperty("MONEY_LICENSE_PUBLIC_KEY").orNull
    ?: ""
val licensePublicKeyConfigured = licensePublicKey.isNotBlank()
val debugLicensePublicKey = licensePublicKey.ifBlank { devLicensePublicKeyHex }

fun quotedBuildConfig(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

android {
    namespace = "com.example.money"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        // Play / release identity. Debug overrides this so local installs update
        // the existing sideloaded app instead of creating a second empty package.
        applicationId = "com.finhome.money"
        minSdk = 24
        targetSdk = 36
        versionCode = 5
        versionName = "1.2.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "BILLING_STORE", "\"play\"")
        buildConfigField("String", "RUSTORE_CONSOLE_APP_ID", "\"\"")
        buildConfigField("String", "RUSTORE_PAY_SCHEME", "\"money-rustore\"")
        buildConfigField("String", "RUSTORE_DEEPLINK_SCHEME", "\"money-rustore\"")
        buildConfigField("boolean", "LICENSE_PUBLIC_KEY_PRODUCTION", licensePublicKeyConfigured.toString())
        manifestPlaceholders["rustoreConsoleAppId"] = ""
        manifestPlaceholders["rustorePayScheme"] = "money-rustore"
    }

    flavorDimensions += "store"
    productFlavors {
        create("play") {
            dimension = "store"
            isDefault = true
            buildConfigField("String", "BILLING_STORE", "\"play\"")
        }
        create("rustore") {
            dimension = "store"
            buildConfigField("String", "BILLING_STORE", "\"rustore\"")
            val rustoreAppId = providers.environmentVariable("MONEY_RUSTORE_CONSOLE_APP_ID").orNull
                ?: providers.gradleProperty("money.rustoreConsoleAppId").orNull
                ?: providers.gradleProperty("MONEY_RUSTORE_CONSOLE_APP_ID").orNull
                ?: ""
            val rustoreScheme = providers.environmentVariable("MONEY_RUSTORE_DEEPLINK_SCHEME").orNull
                ?: providers.gradleProperty("money.rustoreDeeplinkScheme").orNull
                ?: providers.gradleProperty("MONEY_RUSTORE_DEEPLINK_SCHEME").orNull
                ?: "money-rustore"
            buildConfigField("String", "RUSTORE_CONSOLE_APP_ID", quotedBuildConfig(rustoreAppId))
            buildConfigField("String", "RUSTORE_PAY_SCHEME", quotedBuildConfig(rustoreScheme))
            buildConfigField("String", "RUSTORE_DEEPLINK_SCHEME", quotedBuildConfig(rustoreScheme))
            manifestPlaceholders["rustoreConsoleAppId"] = rustoreAppId
            manifestPlaceholders["rustorePayScheme"] = rustoreScheme
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(requireNotNull(releaseStoreFile))
                storePassword = requireNotNull(releaseStorePassword)
                keyAlias = requireNotNull(releaseKeyAlias)
                keyPassword = requireNotNull(releaseKeyPassword)
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "LICENSE_PUBLIC_KEY", quotedBuildConfig(debugLicensePublicKey))
            // Debug: official test/demo ad IDs (overridable via env/Gradle/local.properties).
            buildConfigField("String", "ADMOB_APP_ID", quotedBuildConfig(debugAdMobAppId))
            buildConfigField("String", "ADMOB_BANNER_ID", quotedBuildConfig(debugAdMobBannerId))
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", quotedBuildConfig(debugAdMobInterstitialId))
            buildConfigField("String", "YANDEX_BANNER_ID", quotedBuildConfig(debugYandexBannerId))
            buildConfigField("String", "YANDEX_INTERSTITIAL_ID", quotedBuildConfig(debugYandexInterstitialId))
            manifestPlaceholders["admobAppId"] = debugAdMobAppId
        }
        release {
            buildConfigField("String", "LICENSE_PUBLIC_KEY", quotedBuildConfig(licensePublicKey))
            // Release: verified production ad IDs (overridable via env/Gradle/local.properties).
            buildConfigField("String", "ADMOB_APP_ID", quotedBuildConfig(releaseAdMobAppId))
            buildConfigField("String", "ADMOB_BANNER_ID", quotedBuildConfig(releaseAdMobBannerId))
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", quotedBuildConfig(releaseAdMobInterstitialId))
            buildConfigField("String", "YANDEX_BANNER_ID", quotedBuildConfig(releaseYandexBannerId))
            buildConfigField("String", "YANDEX_INTERSTITIAL_ID", quotedBuildConfig(releaseYandexInterstitialId))
            manifestPlaceholders["admobAppId"] = releaseAdMobAppId
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    lint {
        baseline = file("lint-baseline.xml")
        abortOnError = true
        checkReleaseBuilds = true
    }
    sourceSets {
        getByName("debug").assets.srcDir("$projectDir/schemas")
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.systemProperty("money.robolectric", "true")
        }
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

androidComponents {
    onVariants(selector().withBuildType("debug")) { variant ->
        variant.applicationId.set("com.example.money")
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

if (providers.gradleProperty("money.composeReports").orNull == "true") {
    composeCompiler {
        reportsDestination.set(layout.buildDirectory.dir("compose-reports"))
        metricsDestination.set(layout.buildDirectory.dir("compose-reports"))
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)
    implementation(libs.ktor.server.websockets)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.websockets)
    implementation(libs.zxing.core)
    implementation(libs.sqlcipher)
    implementation(libs.tesseract)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.security.crypto)
    implementation(libs.bouncycastle.bcprov)
    "playImplementation"(libs.billing.ktx)
    "rustoreImplementation"(libs.rustore.pay)
    implementation(libs.play.services.ads)
    implementation(libs.yandex.mobile.ads)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.json)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.room.testing)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.compose.ui.test.manifest)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}