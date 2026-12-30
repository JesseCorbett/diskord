import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinMultiplatform
import com.vanniktech.maven.publish.SourcesJar
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import java.net.URI

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.plugin.serialization)
    alias(libs.plugins.dokka)
    alias(libs.plugins.versions)
    alias(libs.plugins.vanniktech.maven.publish)
}

group = rootProject.group
version = rootProject.version

dokka {
    dokkaSourceSets.configureEach {
        includes.from("Module.md")
        sourceLink {
            localDirectory.set(file("src/commonMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/main/diskord-util/src/commonMain/kotlin/"))
            remoteLineSuffix.set("#L")
        }
        sourceLink {
            localDirectory.set(file("src/jvmMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/main/diskord-util/src/jvmMain/kotlin/"))
            remoteLineSuffix.set("#L")
        }
    }
}

kotlin {
    explicitApiWarning()

    jvm()

    js {
        nodejs()
        browser {
            testTask {
                enabled = false
            }
        }
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        nodejs()
        browser {
            testTask {
                enabled = false
            }
        }
    }

    macosArm64("mac")
    mingwX64("win")
    linuxX64()
    linuxArm64()

    sourceSets {
        all {
            languageSettings.optIn("kotlin.RequiresOptIn")
            languageSettings.optIn("kotlinx.serialization.ExperimentalSerializationApi")
            languageSettings.optIn("com.jessecorbett.diskord.util.DiskordInternals")
        }

        commonMain {
            dependencies {
                api(project(":diskord-models"))
                api(project(":diskord-rest"))
                api(project(":diskord-gateway"))

                implementation(libs.logging.kotlinLogging)
            }
        }
        commonTest {
            dependencies {
                implementation(libs.kotlin.test.common)
                implementation(libs.kotlin.test.annotations.common)
            }
        }

        getByName("jvmMain") {
            jvmToolchain {
                languageVersion.set(JavaLanguageVersion.of(25))
            }
            dependencies {
                implementation(libs.logging.slf4j.api)
            }
        }
        getByName("jvmTest") {
            jvmToolchain(25)
            dependencies {
                implementation(libs.kotlin.test.junit5)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.ktor.client.mock.jvm)
            }
        }
    }
}

mavenPublishing {
    publishToMavenCentral(automaticRelease = true)
    signAllPublications()

    coordinates(group.toString(), project.name, version.toString())

    configure(
        KotlinMultiplatform(
            javadocJar = JavadocJar.Dokka("dokkaGeneratePublicationHtml"),
            sourcesJar = SourcesJar.Sources()
        )
    )

    pom {
        name.set("diskord-util")
        description.set("Utility functions, extensions, and helpers for the Diskord Discord API wrapper")
        inceptionYear.set("2018")
        url.set("https://github.com/JesseCorbett/diskord")

        licenses {
            license {
                name.set("The Apache Software License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("repo")
            }
        }

        developers {
            developer {
                id.set("jessecorbett")
                name.set("Jesse Corbett")
                email.set("jesselcorbett@gmail.com")
                url.set("https://github.com/JesseCorbett")
            }
        }

        scm {
            url.set("https://github.com/JesseCorbett/diskord")
            connection.set("scm:git:https://github.com/JesseCorbett/diskord.git")
            developerConnection.set("scm:git:https://github.com/JesseCorbett/diskord.git")
        }
    }
}

tasks.named<Test>("jvmTest") {
    useJUnitPlatform()
}
