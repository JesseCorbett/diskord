import java.net.URI

plugins {
    `maven-publish`
    signing

    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.plugin.serialization)
    alias(libs.plugins.dokka)
    alias(libs.plugins.versions)
}

group = rootProject.group
version = rootProject.version

val javadocJar = tasks.register<Jar>("javadocJar") {
    group = "build"
    dependsOn(tasks.named("dokkaGeneratePublicationHtml"))
    archiveBaseName.set("${project.name}-jvm")
    archiveClassifier.set("javadoc")
    from(dokka.dokkaPublications.html.map { it.outputDirectory })
}

dokka {
    dokkaSourceSets.configureEach {
        sourceLink {
            localDirectory.set(file("src/commonMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/master/diskord-rest/src/commonMain/kotlin/"))
            remoteLineSuffix.set("#L")
        }
        sourceLink {
            localDirectory.set(file("src/jsMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/master/diskord-rest/src/commonMain/kotlin/"))
            remoteLineSuffix.set("#L")
        }
        sourceLink {
            localDirectory.set(file("src/jvmMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/master/diskord-rest/src/commonMain/kotlin/"))
            remoteLineSuffix.set("#L")
        }
        sourceLink {
            localDirectory.set(file("src/macMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/master/diskord-rest/src/commonMain/kotlin/"))
            remoteLineSuffix.set("#L")
        }
        sourceLink {
            localDirectory.set(file("src/winMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/master/diskord-rest/src/commonMain/kotlin/"))
            remoteLineSuffix.set("#L")
        }
    }
}

kotlin {
    explicitApiWarning()

    jvm {
        mavenPublication {
            artifact(javadocJar)
        }
    }

    js {
        nodejs()

        mavenPublication {
            artifact(javadocJar)
        }
    }

    macosArm64("mac") {

    }

    mingwX64("win") {

    }

    metadata {
        mavenPublication {
            artifact(javadocJar)
        }
    }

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
                implementation(libs.logging.slf4j.simple)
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
    }
}


publishing {
    publications.withType<MavenPublication> {
        pom {
            name.set("diskord-rest")
            description.set("REST clients for the Diskord Discord API wrapper")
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
                    id.set("jesse corbett")
                    name.set("Jesse Corbett")
                    email.set("jesselcorbett@gmail.com")
                }
            }

            scm {
                url.set("https://github.com/JesseCorbett/diskord")
                connection.set("scm:git:https://github.com/JesseCorbett/diskord.git")
                developerConnection.set("scm:git:https://github.com/JesseCorbett/diskord.git")
            }
        }
    }

    repositories {
        maven {
            name = "gitlab"
            url = uri("https://gitlab.com/api/v4/projects/${System.getenv("CI_PROJECT_ID")}/packages/maven")

            credentials(HttpHeaderCredentials::class) {
                name = "Job-Token"
                value = System.getenv("CI_JOB_TOKEN")
            }

            authentication {
                create<HttpHeaderAuthentication>("header")
            }
        }

        maven {
            name = "ossrhSnapshots"
            url = uri("https://oss.sonatype.org/content/repositories/snapshots/")

            credentials {
                username = System.getenv("OSSRH_USERNAME")
                password = System.getenv("OSSRH_PASSWORD")
            }
        }

        maven {
            name = "ossrhStaging"
            url = uri("https://oss.sonatype.org/service/local/staging/deploy/maven2/")

            credentials {
                username = System.getenv("OSSRH_USERNAME")
                password = System.getenv("OSSRH_PASSWORD")
            }
        }
    }
}

tasks.named<Test>("jvmTest") {
    useJUnitPlatform()

    systemProperty("com.jessecorbett.diskord.debug", project.findProperty("com.jessecorbett.diskord.debug") ?: false)
}

val signingKey = project.findProperty("signingKey") as String?
val signingPassword = project.findProperty("signingPassword") as String?

signing {
    if (signingKey != null && signingPassword != null) {
        useInMemoryPgpKeys(signingKey, signingPassword)
        publishing.publications.forEach { sign(it) }
    }
}

tasks {
    withType<PublishToMavenRepository>().configureEach {
        dependsOn("signJvmPublication", "signJsPublication")
    }
}
