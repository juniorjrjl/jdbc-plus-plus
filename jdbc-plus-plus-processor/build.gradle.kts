plugins {
    java
    jacoco
    `maven-publish`
    signing
    id("com.gradleup.nmcp")
}

repositories {
    mavenCentral()
}

val mockitoAgent = configurations.create("mockitoAgent")

dependencies {
    implementation(project(":jdbc-plus-plus-api"))

    implementation(libs.javapoet)
    implementation(libs.jspecify)

    mockitoAgent(libs.mockito.core) { isTransitive = false }

    testImplementation(libs.assertj.core)
    testImplementation(libs.compileTesting)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter.api)
    testImplementation(libs.junit.jupiter.params)
    testImplementation(libs.mockito.junit.jupiter)

    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
}

java {
    withSourcesJar()
    withJavadocJar()
}

val projectUrl = providers.gradleProperty("projectUrl")
    .orElse("https://github.com/juniorjrjl/jdbc-plus-plus")
val licenseName = providers.gradleProperty("projectLicenseName")
    .orElse("Apache License, Version 2.0")
val licenseUrl = providers.gradleProperty("projectLicenseUrl")
    .orElse("https://www.apache.org/licenses/LICENSE-2.0.txt")
val developerId = providers.gradleProperty("developerId")
    .orElse("juniorjrjl")
val developerName = providers.gradleProperty("developerName")
    .orElse("José Luiz Abreu Cardoso Junior")
val developerEmail = providers.gradleProperty("developerEmail")
    .orElse("jdevcursos@gmail.com")
val scmConnection = providers.gradleProperty("scmConnection")
    .orElse("scm:git:https://github.com/juniorjrjl/jdbc-plus-plus.git")
val scmDeveloperConnection = providers.gradleProperty("scmDeveloperConnection")
    .orElse("scm:git:ssh://git@github.com/juniorjrjl/jdbc-plus-plus.git")
val repositoryUrl = providers.gradleProperty("publishRepositoryUrl").orNull
val repositoryUsername = providers.gradleProperty("publishRepositoryUsername").orNull
val repositoryPassword = providers.gradleProperty("publishRepositoryPassword").orNull
val signingKey = providers.gradleProperty("signingKeyFile")
    .orNull
    ?.let { file(it).readText() }
val signingPassword = providers.gradleProperty("signingPassword").orNull

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
            artifactId = "jdbc-plus-plus-processor"
            pom {
                name.set("JDBC++ Processor")
                description.set("Annotation processor that generates JDBC++ DAO implementations")
                url.set(projectUrl)
                licenses {
                    license {
                        name.set(licenseName)
                        url.set(licenseUrl)
                    }
                }
                if (developerName != null) {
                    developers {
                        developer {
                            if (developerId != null) id.set(developerId)
                            name.set(developerName)
                            if (developerEmail != null) email.set(developerEmail)
                        }
                    }
                }
                scm {
                    url.set(projectUrl)
                    connection.set(scmConnection)
                    developerConnection.set(scmDeveloperConnection)
                }
            }
        }
    }
    repositories {
        maven {
            name = "staging"
            url = uri(layout.buildDirectory.dir("repo"))
        }
        if (repositoryUrl != null) {
            maven {
                name = "release"
                url = uri(repositoryUrl)
                if (repositoryUsername != null || repositoryPassword != null) {
                    credentials {
                        username = repositoryUsername
                        password = repositoryPassword
                    }
                }
            }
        }
    }
}

signing {
    if (signingKey != null) {
        useInMemoryPgpKeys(signingKey, signingPassword)
        sign(publishing.publications)
    } else if (signingPassword != null) {
        throw GradleException("signingKey must be provided when signingPassword is set")
    }
}

tasks.jacocoTestReport {
    reports {
        xml.required = false
        csv.required = false
        html.outputLocation = layout.buildDirectory.dir("jacocoHtml")
    }
}

tasks.withType<Test>().configureEach {
    jvmArgs(
        "-javaagent:${configurations.getByName("mockitoAgent").asPath}"
    )
}

tasks.withType<Test> {
    useJUnitPlatform()
    jvmArgs("-javaagent:${mockitoAgent.asPath}")
    finalizedBy(tasks.jacocoTestReport)
    //systemProperty("test.seed", System.getProperty("test.seed") ?: "")
}