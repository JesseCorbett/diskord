plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.plugin.serialization)
}

group = rootProject.group
version = rootProject.version

kotlin {
    jvmToolchain(25)
    jvm()

    sourceSets {
        all {
            languageSettings.optIn("kotlin.RequiresOptIn")
            languageSettings.optIn("kotlinx.serialization.ExperimentalSerializationApi")
            languageSettings.optIn("com.jessecorbett.diskord.util.DiskordInternals")
        }

        commonTest {
            dependencies {
                implementation(project(":diskord-models"))
                implementation(project(":diskord-rest"))
                implementation(project(":diskord-gateway"))
                implementation(project(":diskord-util"))

                implementation(libs.kotlin.test.junit5)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.logging.kotlinLogging)
                implementation(libs.logging.slf4j.simple)
                implementation(libs.ktor.client.cio)
                implementation(libs.ktor.client.websockets)
            }
        }
    }
}

tasks.named<Test>("jvmTest") {
    useJUnitPlatform()

    // Pass environment variables and system properties to the test runner
    listOf("TEST_BOT_TOKEN", "TEST_GUILD_ID", "TEST_CHANNEL_ID").forEach { key ->
        System.getenv(key)?.let { environment(key, it) }
        System.getProperty(key)?.let { systemProperty(key, it) }
    }
}
