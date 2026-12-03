plugins {
    id("com.android.application")
    //id("org.jetbrains.kotlin.android") version "2.3.10"
    id("org.jetbrains.kotlin.plugin.serialization") version "2.4.21"
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.gms.google-services")
    id("io.sentry.android.gradle") version "6.27.0"
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "com.marks2games.gravitygame"
    compileSdk = 37
    ndkVersion = "28.0.13004108"

    lint {
        checkReleaseBuilds = false
    }

    signingConfigs {
        create("release") {
            storeFile = providers.gradleProperty("releaseStoreFile").orNull?.let { file(it) }
            storePassword = providers.gradleProperty("storePassword").orNull
            keyAlias = providers.gradleProperty("keyAlias").orNull
            keyPassword = providers.gradleProperty("keyPassword").orNull
            storeType = "PKCS12"
        }
    }

    defaultConfig {
        applicationId = "com.marks2games.gravitygame"
        minSdk = 29
        targetSdk = 36
        versionCode = 14
        versionName = "1.3.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        debug{
            enableUnitTestCoverage = providers.gradleProperty("battleCoverage").orNull == "true"
            isMinifyEnabled = false
            isShrinkResources = false
            isDebuggable = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        release{
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
            ndk {
                debugSymbolLevel = "FULL"
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    /*
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
            freeCompilerArgs.add("-jvm-default=enable")
        }
    }
    */

    // Defense in depth: service account credentials must never enter an APK/AAB.
    androidResources {
        ignoreAssetsPattern += ":service-account*.json:service_account*.json"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/*"
        }
        jniLibs {
            keepDebugSymbols += setOf(
                "**/libandroidx.graphics.path.so",
                "**/libdatastore_shared_counter.so",
                "**/libsentry-android.so",
                "**/libsentry.so",
            )
        }
    }
    bundle {
        language{
            enableSplit = false
        }
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("-Xlint:deprecation")
}


sentry {
    includeProguardMapping = true
    autoUploadProguardMapping = true
    includeDependenciesReport = true
}

dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.compose.foundation.layout)
    // Explicit dependency for serialized models and their JSON tests.
    implementation(libs.kotlinx.serialization.json)

    //Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    //Coin. For getting image from URL
    implementation(libs.coil.compose)

    //Credential manager
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    //Sentry
    implementation(libs.sentry.android)
    implementation(libs.sentry.compose.android)
    implementation(libs.sentry.android.navigation)
    implementation(libs.sentry.kotlin.extensions1)

    //Play Games Services
    implementation(libs.play.services.auth)

    //Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.functions)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.common)

    //gRPC (firestore used it for network operation)
    implementation(libs.grpc.okhttp)

    //Compose navigation
    implementation(libs.androidx.navigation.compose)

    //Coroutines
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)

    //Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    //Constraint layout
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.constraintlayout.compose)

    //Testing
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.kotlin)
    testImplementation(libs.mockk)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.android.compiler)
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.android.compiler)
}


val battleScenarios = providers.gradleProperty("battleScenarios").orElse("0")
val battleExactIds = providers.gradleProperty("battleExactIds").orElse("true")
val battleSeed = providers.gradleProperty("battleSeed").orElse("1000")
val replayDirectory = if (battleExactIds.get().toBoolean()) "exact" else "type-count"
val simulationReports = layout.buildDirectory.dir("reports/battle-simulation/master/$replayDirectory")
val battleCsv = simulationReports.map { it.file("results.csv") }

tasks.withType<Test>().configureEach {
    if (name == "testDebugUnitTest") {
        systemProperty("battle.scenarios", battleScenarios.get())
        systemProperty("battle.exactIds", battleExactIds.get())
        systemProperty("battle.seed", battleSeed.get())
        if (battleScenarios.get().toInt() > 0) {
            systemProperty("battle.csv", battleCsv.get().asFile.absolutePath)
            outputs.dir(simulationReports)
        }
    }
}

hilt {
    enableAggregatingTask = true
}

tasks.configureEach {
    if (name.contains("AarMetadata")) {
        enabled = false
    }
}
