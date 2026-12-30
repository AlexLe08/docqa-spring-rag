plugins {
    java
    jacoco
    alias(libs.plugins.spotless)
    // bootRun and bootJar; versions come from the BOM below, not from
    // Spring's dependency-management plugin.
    alias(libs.plugins.spring.boot)
}

group = "dev.alexle"
version = "0.1.0-SNAPSHOT"
description = "DocQA: a document question-answering service in Java and Spring Boot. Upload documents, and it answers questions about them with an LLM, citing the passages it used (retrieval-augmented generation over Postgres and pgvector)."

// Java 25 (LTS): Gradle finds an installed JDK 25 and fails without one.
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    // Spring Boot's BOM sets the versions of everything below, tests included.
    implementation(platform(libs.spring.boot.bom))
    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.flyway)
    runtimeOnly(libs.flyway.database.postgresql)
    runtimeOnly(libs.postgresql)

    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.boot.testcontainers)
    testImplementation(libs.testcontainers.junit.jupiter)
    testImplementation(libs.testcontainers.postgresql)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// Every warning fails the build, as lint does in the other languages.
tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

tasks.test {
    useJUnitPlatform()
    // Testcontainers talks to Docker through JNA, which Java 25 warns
    // about unless native access is allowed.
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    finalizedBy(tasks.jacocoTestReport)
}

// Formatting: google-java-format. `./gradlew spotlessApply` fixes it;
// `./gradlew check` fails on unformatted code.
spotless {
    java {
        googleJavaFormat()
    }
}

// Coverage: the report in build/reports/jacoco/, and `./gradlew check`
// fails below the minimum. Raise it as coverage rises, never lower it to
// pass.
jacoco {
    toolVersion = libs.versions.jacoco.get()
}

// The entry point only wires things together.
val coveredClasses = files(
    sourceSets.main.get().output.classesDirs.map { dir ->
        fileTree(dir) { exclude("**/DocqaApplication.class") }
    },
)

tasks.jacocoTestReport {
    classDirectories.setFrom(coveredClasses)
}

tasks.jacocoTestCoverageVerification {
    classDirectories.setFrom(coveredClasses)
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.jacocoTestCoverageVerification)
}
