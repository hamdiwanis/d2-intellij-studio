plugins {
    id("org.jetbrains.intellij") version "1.15.0"
}

group = "com.hamdiwanis.d2"
version = "0.0.7"

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.yegor256:jaxec:0.3.1")
}

// Include the generated files in the source set
sourceSets {
    main {
        java {
            srcDirs("src/main/gen")
        }
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
}

// Configure Gradle IntelliJ Plugin
// Read more: https://plugins.jetbrains.com/docs/intellij/tools-gradle-intellij-plugin.html
intellij {
    version.set("2023.3.2")
    type.set("IC") // Target IDE Platform

    plugins.set(listOf("com.intellij.platform.images"))
}

tasks {
    patchPluginXml {
        sinceBuild.set("222")
        untilBuild.set("*-*.*.*")
    }

    signPlugin {
        certificateChain.set(System.getenv("CERTIFICATE_CHAIN"))
        privateKey.set(System.getenv("PRIVATE_KEY"))
        password.set(System.getenv("PRIVATE_KEY_PASSWORD"))
    }

    publishPlugin {
        token.set(System.getenv("PUBLISH_TOKEN"))
    }
}
