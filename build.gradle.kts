import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.intellij.platform")
}

kotlin {
    jvmToolchain(25)
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.opentest4j:opentest4j:1.3.0")

    intellijPlatform {
        local(providers.gradleProperty("platformLocalPath"))
        bundledPlugin("com.jetbrains.php")
        testFramework(TestFrameworkType.Platform, providers.gradleProperty("testFrameworkVersion").get())
        pluginVerifier()
    }
}

intellijPlatform {
    buildSearchableOptions = false
    instrumentCode = false

    pluginVerification {
        ides {
            local(file(providers.gradleProperty("platformLocalPath").get()))
        }
    }

    pluginConfiguration {
        ideaVersion {
            sinceBuild = "262"
            untilBuild = provider { null }
        }
    }
}
