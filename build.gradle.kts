import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.gradle.internal.extensions.stdlib.capitalized
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register

plugins {
    kotlin("jvm") version "2.2.20"
    id("java")
    id("com.gradleup.shadow") version "9.0.0-rc2"
}

group = "dev.itskimlot.captive"
version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    implementation(kotlin("stdlib"))
    compileOnly("org.jetbrains.kotlin:kotlin-stdlib:2.2.0")
    compileOnly("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    compileOnly("io.papermc.paper:paper-api:1.21.10-R0.1-SNAPSHOT")
    compileOnly("net.dmulloy2:ProtocolLib:5.4.0")
}

kotlin {
    jvmToolchain(21)
}

tasks.processResources {
    filesMatching("plugin.yml") {
        expand("version" to version)
    }
}

tasks.register<ShadowJar>("fatJar") {
    archiveBaseName.set(rootProject.name.capitalized())
    archiveClassifier.set("")
    archiveVersion.set(version.toString())

    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    mergeServiceFiles()

    from(sourceSets.main.get().output)
    configurations = listOf(project.configurations.runtimeClasspath.get())
}

tasks.register("testJar") {
    dependsOn("fatJar")
    doLast {
        val jar = tasks.named<ShadowJar>("fatJar").get().archiveFile.get().asFile
        val dest = file("/home/itskimlot/Desktop/mcserver/captive_v1_21_8/plugins")

        if (jar.exists()) {
            copy {
                from(jar)
                into(dest)
            }
            println("✅ 복사 완료: ${jar.name} → ${dest.absolutePath}")
        } else {
            println("❌ JAR 파일이 존재하지 않음: ${jar.absolutePath}")
        }
    }
}

tasks.build {
    dependsOn("fatJar", "testJar")
}