plugins {
    kotlin("jvm") version "2.0.20"
    kotlin("plugin.serialization") version "2.0.20"
    application
}

group = "com.rindawn"
version = "1.0.0"

val ktorVersion = "2.3.12"
val exposedVersion = "0.54.0"
val flywayVersion = "10.17.3"

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("com.rindawn.backend.ApplicationKt")
}

dependencies {
    // Ktor server
    implementation("io.ktor:ktor-server-core-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-netty-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-content-negotiation-jvm:$ktorVersion")
    implementation("io.ktor:ktor-serialization-kotlinx-json-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-auth-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-auth-jwt-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-status-pages-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-call-logging-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-cors-jvm:$ktorVersion")

    // Ktor client (Gemini API + Google token verification)
    implementation("io.ktor:ktor-client-core-jvm:$ktorVersion")
    implementation("io.ktor:ktor-client-cio-jvm:$ktorVersion")
    implementation("io.ktor:ktor-client-content-negotiation-jvm:$ktorVersion")

    // Database
    implementation("org.jetbrains.exposed:exposed-core:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-jdbc:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-java-time:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-json:$exposedVersion")
    implementation("org.postgresql:postgresql:42.7.4")
    implementation("com.zaxxer:HikariCP:5.1.0")
    implementation("org.flywaydb:flyway-core:$flywayVersion")
    implementation("org.flywaydb:flyway-database-postgresql:$flywayVersion")

    // Utilities
    implementation("io.github.cdimascio:dotenv-kotlin:6.4.2")
    implementation("at.favre.lib:bcrypt:0.10.2")
    implementation("org.apache.commons:commons-csv:1.11.0")
    implementation("ch.qos.logback:logback-classic:1.5.8")

    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}

// `gradlew seed` -> import CSV datasets from ./datasets into PostgreSQL, then exit.
tasks.register<JavaExec>("seed") {
    group = "application"
    description = "Import datasets (plants, nurseries, contractors) into the database."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.rindawn.backend.ApplicationKt")
    args = listOf("seed")
    workingDir = projectDir
}

tasks.named<JavaExec>("run") {
    workingDir = projectDir
}
