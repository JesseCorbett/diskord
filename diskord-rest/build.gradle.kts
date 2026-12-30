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
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/main/diskord-rest/src/commonMain/kotlin/"))
            remoteLineSuffix.set("#L")
        }
        sourceLink {
            localDirectory.set(file("src/jsMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/main/diskord-rest/src/jsMain/kotlin/"))
            remoteLineSuffix.set("#L")
        }
        sourceLink {
            localDirectory.set(file("src/jvmMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/main/diskord-rest/src/jvmMain/kotlin/"))
            remoteLineSuffix.set("#L")
        }
        sourceLink {
            localDirectory.set(file("src/macMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/main/diskord-rest/src/macMain/kotlin/"))
            remoteLineSuffix.set("#L")
        }
        sourceLink {
            localDirectory.set(file("src/winMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/main/diskord-rest/src/winMain/kotlin/"))
            remoteLineSuffix.set("#L")
        }
        sourceLink {
            localDirectory.set(file("src/linuxMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/main/diskord-rest/src/linuxMain/kotlin/"))
            remoteLineSuffix.set("#L")
        }
        sourceLink {
            localDirectory.set(file("src/wasmJsMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/main/diskord-rest/src/wasmJsMain/kotlin/"))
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

                implementation(libs.logging.kotlinLogging)

                implementation(libs.ktor.client.core)
                implementation(libs.ktor.serialization.kotlinx.json)
                implementation(libs.ktor.client.content.negotiation)
                implementation(libs.ktor.client.logging.core)
            }
        }
        commonTest {
            dependencies {
                implementation(libs.kotlin.test.common)
                implementation(libs.kotlin.test.annotations.common)
            }
        }

        getByName("jvmMain") {
            jvmToolchain(25)
            dependencies {
                implementation(libs.logging.slf4j.api)
                implementation(libs.ktor.client.cio)
                implementation(libs.ktor.client.logging.jvm)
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

        getByName("jsMain") {
            dependencies {
                implementation(libs.ktor.client.js)
            }
        }

        getByName("macMain") {
            dependencies {
                implementation(libs.ktor.client.darwin)
            }
        }

        getByName("winMain") {
            dependencies {
                implementation(libs.ktor.client.winhttp)
            }
        }

        linuxMain.dependencies {
            implementation(libs.ktor.client.cio)
        }

        getByName("wasmJsMain") {
            dependencies {
                implementation(libs.ktor.client.js)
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
        name.set("diskord-rest")
        description.set("REST clients for the Diskord Discord API wrapper")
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

    systemProperty("com.jessecorbett.diskord.debug", project.findProperty("com.jessecorbett.diskord.debug") ?: false)
}
