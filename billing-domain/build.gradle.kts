plugins {
    `java-library`
    id("com.diffplug.spotless") version "8.12.0"
}

group = "io.github.frikit.rdg.examples"

val rdgCoreVersion = providers.gradleProperty("rdgCoreVersion").get()
val rdgJavaVersion = providers.gradleProperty("rdgJavaVersion").get()

dependencies {
    // The model carries Jakarta Bean Validation constraints; the API is all the library needs.
    api("jakarta.validation:jakarta.validation-api:3.1.1")

    testImplementation("io.github.frikit:random-data-generator-core:$rdgCoreVersion")
    testImplementation("io.github.frikit:random-data-generator-junit:$rdgJavaVersion")
    testImplementation("org.hibernate.validator:hibernate-validator:9.2.0.Final")
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter-api")
    testImplementation("org.junit.jupiter:junit-jupiter-params")
    testImplementation("org.junit.platform:junit-platform-testkit")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    // Built with JDK 21, compiled for Java 17, the oldest Java the family supports.
    options.release.set(17)
    options.encoding = "UTF-8"
    // Constructor parameter names, so object generation can match a record component to its constraints by name.
    options.compilerArgs.add("-parameters")
}

tasks.test {
    useJUnitPlatform()
    // The replay test runs the failing fixtures itself, through the JUnit Platform test kit; the conditions that
    // keep them out of the normal run stay active here.
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

spotless {
    java {
        target("src/**/*.java")
        palantirJavaFormat("2.103.0")
        formatAnnotations()
        licenseHeaderFile(rootProject.file("../LICENSE_HEADER"))
    }
    kotlinGradle {
        target("*.gradle.kts")
        ktlint("1.8.0")
    }
}
