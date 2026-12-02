import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose") version "1.12.2"
}

kotlin.compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.windows_x64)
}

compose.desktop {
    application {
        mainClass = "com.marks2games.gravitygame.desktop.MainKt"
        // The image takes only our compiled launcher JAR and its runtime classpath.
        val launcherJar = tasks.named<Jar>("jar")
        disableDefaultConfiguration()
        dependsOn("jar")
        fromFiles(launcherJar, configurations.runtimeClasspath)
        mainJar.set(launcherJar.flatMap { it.archiveFile })
        nativeDistributions {
            targetFormats(TargetFormat.Exe)
            packageName = "GravityGame"
            packageVersion = "1.0.0"
        }
    }
}
