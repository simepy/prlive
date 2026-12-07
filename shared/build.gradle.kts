import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.androidMultiplatformLibrary)
}

// Address of the server (see server/README.md), from the PRLIVE_SERVER_URL environment variable,
// `prlive.serverUrl` in local.properties, or the project's server. Empty disables the cities that need it.
val serverUrl: Provider<String> = providers.environmentVariable("PRLIVE_SERVER_URL")
    .orElse(
        providers.fileContents(rootProject.layout.projectDirectory.file("local.properties")).asText.map { text ->
            Properties().apply { load(text.reader()) }.getProperty("prlive.serverUrl")
        },
    )
    .orElse("https://prlive-server.nextmiracle.eu")
    .map { it.trim().trimEnd('/') }

val generateServerConfig = tasks.register("generateServerConfig") {
    val url = serverUrl
    val outputDir = layout.buildDirectory.dir("generated/serverConfig/kotlin")
    inputs.property("serverUrl", url)
    outputs.dir(outputDir)
    doLast {
        val value = url.get()
        require(value.isEmpty() || Regex("""https?://[^\s"$\\]+""").matches(value)) { "Invalid server address: $value" }
        val file = outputDir.get().file("fr/prlive/shared/ServerConfig.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package fr.prlive.shared
            |
            |/** Generated from PRLIVE_SERVER_URL, `prlive.serverUrl` in local.properties, or the project's server. */
            |internal object ServerConfig {
            |    /** Base URL of the server, or empty when the build disables it. */
            |    const val URL: String = "$value"
            |}
            |""".trimMargin(),
        )
    }
}

kotlin {
    android {
        namespace = "fr.prlive.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        withHostTest {}
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generateServerConfig)
        }
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }
}
