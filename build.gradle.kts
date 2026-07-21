plugins {
    id("org.jetbrains.intellij") version "1.15.0"
}

group = "com.hamdiwanis.d2"
version = "0.0.9"

repositories {
    mavenCentral()
}

val platformVersion = "2026.2"

dependencies {
    implementation("com.yegor256:jaxec:0.3.1")

    // The image preview uses org.intellij.images...JCefImageViewer, which since
    // 2024.x lives in the "intellij.platform.images.jcef" content module, packaged
    // as a nested lib/modules/*.jar that the 1.x Gradle IntelliJ plugin does not
    // put on the compile classpath. It is present at runtime (declared via
    // <depends>com.intellij.platform.images</depends>), so we only need it at
    // compile time. Discover it from the downloaded SDK so no cache hash is baked in.
    compileOnly(
        files(
            provider {
                val idea = file(
                    "${System.getProperty("user.home")}/.gradle/caches/modules-2/files-2.1/" +
                        "com.jetbrains.intellij.idea/ideaIC/$platformVersion"
                )
                idea.walkTopDown().firstOrNull { it.name == "intellij.platform.images.jcef.jar" }
                    ?: error("intellij.platform.images.jcef.jar not found under $idea — is the $platformVersion SDK downloaded?")
            }
        )
    )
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
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

// IntelliJ 2026.2 is built with JBR 25 (class file version 69), which a JDK 21
// compiler cannot read. Fork javac to a JDK 25 (the bundled JetBrains Runtime)
// while still emitting Java 21 bytecode for the plugin itself.
val jbr25Home = file("/Applications/IntelliJ IDEA.app/Contents/jbr/Contents/Home")

tasks.withType<JavaCompile> {
    // Emit Java 21 bytecode against the Java 21 base APIs (ct.sym), so the plugin
    // runs on the platform's JBR regardless of the JDK 25 compiler.
    options.release.set(21)
    if (jbr25Home.exists()) {
        options.isFork = true
        options.forkOptions.javaHome = jbr25Home
    }
}

// Configure Gradle IntelliJ Plugin
// Read more: https://plugins.jetbrains.com/docs/intellij/tools-gradle-intellij-plugin.html
intellij {
    version.set(platformVersion)
    type.set("IC") // Target IDE Platform

    plugins.set(listOf("com.intellij.platform.images"))
}

tasks {
    // The plugin contributes no searchable settings, and running this task launches
    // a headless 262 IDE that the 1.x plugin runner cannot drive. Skip it.
    buildSearchableOptions {
        enabled = false
    }

    patchPluginXml {
        // The preview uses com.intellij.platform.images.jcef.JCefImageViewer, which
        // only exists in 2024.x+ (packaged in the split images content module). The
        // plugin can no longer load on older IDEs, so the floor is raised to 262.
        sinceBuild.set("262")
        untilBuild.set(provider { null })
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
