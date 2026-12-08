import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.20.1"
    id("org.jetbrains.intellij.platform.grammarkit") version "2.20.1"
}

group = "com.hamdiwanis.d2"
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        // Build against a downloaded IDE by default. To build against an IDE that is
        // already installed (no download), pass -PlocalIdePath=/path/to/IDE.
        val localIdePath = providers.gradleProperty("localIdePath")
        if (localIdePath.isPresent) {
            local(localIdePath.get())
        } else {
            intellijIdea(providers.gradleProperty("platformVersion"))
        }
        // The preview is drawn by the embedded browser, which newer IDEs ship as a bundled plugin.
        bundledPlugin("com.intellij.modules.jcef")
        // Only for the tests: block strings are Markdown unless they say otherwise.
        testBundledPlugin("org.intellij.plugins.markdown")
        testFramework(TestFrameworkType.Platform)
        pluginVerifier()
        zipSigner()
    }
    testImplementation("junit:junit:4.13.2")
}

// Generated lexer/parser/PSI live next to the hand-written sources.
sourceSets {
    main {
        java {
            srcDirs("src/main/gen")
        }
    }
}

// The IDE classes are compiled for a newer JVM than the plugin targets, so compile
// with a recent JDK (downloaded automatically if missing) but emit Java 21 bytecode.
java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(providers.gradleProperty("javaToolchain").get().toInt()))
    }
}

intellijPlatform {
    pluginConfiguration {
        version = providers.gradleProperty("pluginVersion")
        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
            untilBuild = provider { null }
        }
    }

    signing {
        certificateChain = providers.environmentVariable("CERTIFICATE_CHAIN")
        privateKey = providers.environmentVariable("PRIVATE_KEY")
        password = providers.environmentVariable("PRIVATE_KEY_PASSWORD")
    }

    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
    }

    pluginVerification {
        ides {
            // Checks against the one IDE the plugin is built with, so nothing else is downloaded.
            // recommended() instead checks every supported release, at several GB of download each.
            val verifierIdePath = providers.gradleProperty("localIdePath")
            if (verifierIdePath.isPresent) {
                local(verifierIdePath.get())
            } else {
                create(IntelliJPlatformType.IntellijIdea, providers.gradleProperty("platformVersion"))
            }
        }
    }
}

tasks {
    withType<JavaCompile> {
        options.release.set(21)
        options.encoding = "UTF-8"
        options.compilerArgs.add("-Xlint:deprecation")
    }

    generateLexer {
        sourceFile.set(file("src/main/grammars/D2.flex"))
        targetRootOutputDir.set(file("src/main/gen"))
    }

    generateParser {
        sourceFile.set(file("src/main/grammars/D2.bnf"))
        targetRootOutputDir.set(file("src/main/gen"))
        pathToParser.set("com/hamdiwanis/d2/parser/D2Parser.java")
        pathToPsiRoot.set("com/hamdiwanis/d2/psi")
        purgeOldFiles.set(true)
    }

    compileJava {
        dependsOn(generateLexer, generateParser)
    }

    test {
        useJUnit()
    }

    // The sandbox IDE started by `./gradlew runIde`: skip the first-run dialogs.
    runIde {
        jvmArgs(
            "-Didea.trust.all.projects=true",
            "-Dide.show.tips.on.startup.default.value=false",
            "-Djb.consents.confirmation.enabled=false",
            "-Djb.privacy.policy.text=<!--999.999-->",
        )
    }
}
