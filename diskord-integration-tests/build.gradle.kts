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
                implementation(project(":diskord-bot"))

                implementation(libs.kotlin.test.junit5)
                implementation(libs.kotlinx.coroutines.test)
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
