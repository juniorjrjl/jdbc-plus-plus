plugins {
    id("java")
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":jdbc-plus-plus-api"))

    annotationProcessor(project(":jdbc-plus-plus-processor"))

    testImplementation(project(":jdbc-plus-plus-api"))
    testImplementation(libs.assertj.core)
    testImplementation(libs.datafaker)
    testImplementation(libs.flyway.core)
    testImplementation(libs.flyway.mysql)
    testImplementation(libs.flyway.sqlserver)
    testImplementation(libs.flyway.postgresql)
    testImplementation(libs.flyway.oracle)
    testImplementation(libs.junit.jupiter.api)
    testImplementation(libs.junit.jupiter.params)
    testImplementation(libs.mysql)
    testImplementation(libs.sqlserver)
    testImplementation(libs.postgresql)
    testImplementation(libs.oracle)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.testcontainers)
    testImplementation(libs.testcontainers.junit.jupiter)
    testImplementation(libs.testcontainers.mysql)
    testImplementation(libs.testcontainers.oracle)
    testImplementation(libs.testcontainers.sqlserver)
    testImplementation(libs.testcontainers.postgresql)

    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)

}

val postgreSQLTest = tasks.register<Test>("PostgreSQLTest") {
    group = "verification"
    description = "Run all PostgreSQL tests."
    useJUnitPlatform { includeTags("PostgreSQLTest") }
}

val mySQLTest = tasks.register<Test>("MySQLTest") {
    group = "verification"
    description = "Run all MySQL tests."
    useJUnitPlatform { includeTags("MySQLTest") }
    mustRunAfter(postgreSQLTest)
}

val sqlServerTest = tasks.register<Test>("SQLServerTest") {
    group = "verification"
    description = "Run all SQL Server tests."
    useJUnitPlatform { includeTags("SQLServerTest") }
    mustRunAfter(mySQLTest)
}

val oracleTest = tasks.register<Test>("OracleTest") {
    group = "verification"
    description = "Run all Oracle tests."
    useJUnitPlatform { includeTags("OracleTest") }
    mustRunAfter(sqlServerTest)
}

tasks.test {
    useJUnitPlatform()
    systemProperty("test.seed", System.getProperty("test.seed") ?: "")
    dependsOn(postgreSQLTest, mySQLTest, sqlServerTest, oracleTest)
    enabled = providers.gradleProperty("runDatabaseTests")
        .map(String::toBoolean)
        .getOrElse(false)
}
