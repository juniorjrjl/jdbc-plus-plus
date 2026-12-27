plugins {
    base
    id("com.gradleup.nmcp.aggregation") version "1.6.2"
}

nmcpAggregation {
    centralPortal {
        username = providers.gradleProperty("sonatypeUsername")
            .orElse(providers.environmentVariable("SONATYPE_USERNAME"))
            .orElse("")
            .get()

        password = providers.gradleProperty("sonatypePassword")
            .orElse(providers.environmentVariable("SONATYPE_PASSWORD"))
            .orElse("")
            .get()
        publishingType = "USER_MANAGED"
    }
}

allprojects {
    group = "io.github.juniorjrjl"
    version = "0.0.1"
}

subprojects {
    plugins.withId("java") {
        extensions.configure<JavaPluginExtension> {
            toolchain.languageVersion.set(JavaLanguageVersion.of(21))
        }
    }

    tasks.withType<JavaCompile>().configureEach {
        options.release.set(21)
    }

}

repositories {
    mavenCentral()
}

dependencies {
    nmcpAggregation(project(":jdbc-plus-plus-api"))
    nmcpAggregation(project(":jdbc-plus-plus-processor"))
}
