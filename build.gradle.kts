import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    `maven-publish`
    signing

    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.plugin.serialization) apply false
    alias(libs.plugins.dokka)
}

val diskordVersion = project.property("diskordVersion") as String

group = "com.jessecorbett"
version = diskordVersion

allprojects {
    repositories {
        mavenCentral()
    }

    tasks.withType<KotlinCompile> {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_25
        }
    }

    tasks.matching { it.name.startsWith("dokka") }.configureEach {
        enabled = false
    }
}

dependencies {
    dokka(project(":diskord-models"))
    dokka(project(":diskord-rest"))
    dokka(project(":diskord-gateway"))
    dokka(project(":diskord-util"))
    dokka(project(":diskord-bot"))
}

dokka {
    dokkaPublications.html {
        outputDirectory.set(rootDir.resolve("public"))
    }
}
