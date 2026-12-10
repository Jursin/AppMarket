@file:Suppress("UnstableApiUsage")

import com.android.build.api.variant.FilterConfiguration
import com.android.build.api.variant.impl.VariantOutputImpl
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.aboutlibraries)
}

val appVersionName = "1.0.0"
val appVersionCode = 1

val generatedSrcDir = layout.buildDirectory.dir("generated/projectConfig")
val generatedKotlinDir = generatedSrcDir.get().dir("kotlin").asFile

aboutLibraries {
    export {
        outputFile = file("src/main/assets/aboutlibraries.json")
        prettyPrint = true
    }
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

android {
    namespace = "top.app.market"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "top.jursin.appmarket"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName

        ndk {
            //noinspection ChromeOsAbiSupport
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    sourceSets {
        getByName("main") {
            kotlin.directories.add(generatedKotlinDir.absolutePath)
        }
    }

    val properties = Properties()
    runCatching { project.rootProject.file("local.properties").reader(Charsets.UTF_8).use(properties::load) }
    val keystorePath = properties.getProperty("KEYSTORE_PATH") ?: System.getenv("KEYSTORE_PATH")
    val keystorePwd = properties.getProperty("KEYSTORE_PASS") ?: System.getenv("KEYSTORE_PASS")
    val alias = properties.getProperty("KEY_ALIAS") ?: System.getenv("KEY_ALIAS")
    val pwd = properties.getProperty("KEY_PASSWORD") ?: System.getenv("KEY_PASSWORD")
    if (keystorePath != null) {
        signingConfigs {
            register("github") {
                storeFile = file(keystorePath)
                storePassword = keystorePwd
                keyAlias = alias
                keyPassword = pwd
                enableV3Signing = true
                enableV4Signing = true
            }
        }
    } else {
        signingConfigs {
            register("release") {
                enableV3Signing = true
                enableV4Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            vcsInfo.include = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (keystorePath != null) "github" else "debug")
        }
        debug {
            if (keystorePath != null) signingConfig = signingConfigs.getByName("github")
        }
    }

    androidResources {
        localeFilters.addAll(listOf("en", "zh", "zh-rTW", "zh-rHK"))
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        resources {
            excludes += arrayOf(
                "/META-INF/*",
                "/META-INF/androidx/**",
                "/META-INF/versions/**",
                "/org/bouncycastle/**",
                "/org/apache/commons/**",
                "/kotlin/**",
                "/kotlinx/**",
                "/okhttp3/**",
                "/*.txt",
                "/*.bin",
            )
        }
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(
        layout.projectDirectory.file("compose_compiler_config.conf")
    )
}

val generateVersionInfo = tasks.register("generateVersionInfo") {
    group = "build"
    description = "Generates misc.VersionInfo.kt from the app version name and code."
    val name = appVersionName
    val code = appVersionCode
    inputs.property("versionName", name)
    inputs.property("versionCode", code)
    val outputFile = generatedSrcDir.map { it.file("kotlin/misc/VersionInfo.kt") }
    outputs.file(outputFile)
    doLast {
        val file = outputFile.get().asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            package misc

            object VersionInfo {
                const val APP_NAME = "AppMarket"
                const val VERSION_NAME = "$name"
                const val VERSION_CODE = $code
            }
            """.trimIndent(),
        )
    }
}

tasks.matching { it.name.startsWith("compile") && it.name.endsWith("Kotlin") }.configureEach {
    dependsOn(generateVersionInfo)
}

androidComponents {
    onVariants { variant ->
        val buildType = variant.buildType ?: variant.name
        variant.outputs.forEach { output ->
            val abi =
                output.filters
                    .firstOrNull { it.filterType == FilterConfiguration.FilterType.ABI }
                    ?.identifier
            (output as? VariantOutputImpl)?.outputFileName?.set("appmarket-${abi ?: "universal"}-$buildType.apk")
        }
    }
}

dependencies {
    // UI
    implementation(libs.miuix.ui)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.icons.symbol)
    implementation(libs.miuix.preference)
    implementation(libs.miuix.nav)
    implementation(libs.miuix.squircle)
    implementation(libs.miuix.glass)
    implementation(libs.miuix.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.navigationevent)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.coil.compose)
    implementation(libs.coil.singleton)
    implementation(libs.coil.network.ktor3)
    implementation(libs.compose.media.player)
    implementation(libs.aboutlibraries.core)
    implementation(libs.aboutlibraries.compose.core)

    // Kotlin / Koin
    implementation(libs.kotlinx.collections.immutable)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.datetime)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.koin.core)
    implementation(libs.koin.compose.viewmodel)

    // Network
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.okhttp)

    // Platform
    implementation(libs.hiddenapibypass)
    implementation(libs.rikka.shizuku.api)
    implementation(libs.rikka.shizuku.provider)
    implementation(libs.dhizuku.api)
}
