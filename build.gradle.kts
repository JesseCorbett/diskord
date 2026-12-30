import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.plugin.serialization) apply false
    alias(libs.plugins.dokka)
    alias(libs.plugins.vanniktech.maven.publish) apply false
}

val baseVersion = project.property("diskordVersion") as String
val ciTag = System.getenv("CI_COMMIT_TAG")
    ?: System.getenv("GITHUB_REF_NAME")?.takeIf { System.getenv("GITHUB_REF_TYPE") == "tag" }
val ciBranch = System.getenv("CI_COMMIT_BRANCH")
    ?: System.getenv("GITHUB_REF_NAME")?.takeIf { System.getenv("GITHUB_REF_TYPE") == "branch" }

val diskordVersion = (project.findProperty("diskordVersionOverride") as String?)
    ?.takeIf { it.isNotBlank() }
    ?: ciTag?.removePrefix("v")?.takeIf { Regex("""^\d+\.\d+\.\d+(-.+)?$""").matches(it) }
    ?: if (ciBranch == "main" && !baseVersion.endsWith("-SNAPSHOT")) "$baseVersion-SNAPSHOT" else baseVersion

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
        includes.from("Module.md")
    }
}
