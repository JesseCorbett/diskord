import java.net.URI

plugins {
    `maven-publish`

    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.dokka)
    alias(libs.plugins.versions)
}

group = rootProject.group
version = rootProject.version

val javadocJar = tasks.register<Jar>("javadocJar") {
    group = "build"
    dependsOn(tasks.named("dokkaGeneratePublicationHtml"))
    archiveClassifier.set("javadoc")
    from(dokka.dokkaPublications.html.map { it.outputDirectory })
}

dokka {
    dokkaSourceSets.configureEach {
        sourceLink {
            localDirectory.set(file("src/commonMain/kotlin"))
            remoteUrl.set(URI("https://github.com/JesseCorbett/diskord/blob/master/diskord-bot/src/commonMain/kotlin/"))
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
        mavenPublication {
            artifact(javadocJar)
        }
    }

    mingwX64("win") {
        mavenPublication {
            artifact(javadocJar)
        }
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
                api(project(":diskord-util"))

                api(libs.logging.kotlinLogging)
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
                implementation(libs.logging.slf4j.simple)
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

publishing {
    publications.withType<MavenPublication> {
        pom {
            name.set("diskord-bot")
            description.set("A bot framework and DSL for the Diskord Discord API wrapper")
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
    }
}

tasks.named<Test>("jvmTest") {
    useJUnitPlatform()
}
