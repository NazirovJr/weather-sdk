plugins {
    java
    `java-library`
    `maven-publish`
    id("com.diffplug.spotless") version "6.23.0"
    id("com.github.spotbugs") version "5.0.14"
    id("org.sonarqube") version "4.4.1.3373"
    id("jacoco")
}

group = "com.weather"
version = "1.0.0-SNAPSHOT"
description = "Weather SDK for OpenWeatherMap API"

java {
    sourceCompatibility = JavaVersion.VERSION_24
    targetCompatibility = JavaVersion.VERSION_24
    withJavadocJar()
    withSourcesJar()
}

repositories {
    mavenCentral()
}

dependencies {
    // Core JSON processing
    implementation("com.fasterxml.jackson.core:jackson-databind:2.16.1")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.16.1")
    
    // Logging
    implementation("org.slf4j:slf4j-api:2.0.9")
    implementation("ch.qos.logback:logback-classic:1.5.0")
    
    // Metrics
    implementation("io.micrometer:micrometer-core:1.12.0")
    
    // Testing
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.1")
    testImplementation("org.assertj:assertj-core:3.24.2")
    testImplementation("org.mockito:mockito-core:5.14.2")
    testImplementation("org.mockito:mockito-junit-jupiter:5.14.2")
    testImplementation("com.github.tomakehurst:wiremock-jre8:3.0.1")
    testImplementation("org.testcontainers:testcontainers:1.19.3")
    testImplementation("org.testcontainers:junit-jupiter:1.19.3")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    sourceCompatibility = "24"
    targetCompatibility = "24"
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
        showStandardStreams = true
    }
    finalizedBy(tasks.jacocoTestReport)
}

// Task для запуска примеров
tasks.register<JavaExec>("runExample") {
    group = "application"
    description = "Run ManualTestExample (requires API key)"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.weather.sdk.examples.ManualTestExample")
}

tasks.register<JavaExec>("runDemo") {
    group = "application"
    description = "Run DemoExample (no API key needed)"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.weather.sdk.examples.DemoExample")
}

tasks.register<JavaExec>("runQuickTest") {
    group = "application"
    description = "Run QuickTest with real API (requires API key)"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.weather.sdk.examples.QuickTest")
    if (project.hasProperty("apiKey")) {
        args(project.property("apiKey"))
    }
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
        html.required.set(true)
        html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco"))
    }
    // Skip JaCoCo for Java 24 compatibility issues
    enabled = false
}

tasks.javadoc {
    (options as StandardJavadocDocletOptions).apply {
        encoding = "UTF-8"
        addStringOption("Xdoclint:none", "-quiet")
    }
}

spotless {
    java {
        target("src/**/*.java")
        googleJavaFormat("1.19.2")
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }
}

spotbugs {
    toolVersion.set("4.8.0")
    effort.set(com.github.spotbugs.snom.Effort.MAX)
    reportLevel.set(com.github.spotbugs.snom.Confidence.LOW)
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            pom {
                name.set("Weather SDK")
                description.set("SDK for accessing OpenWeatherMap API")
                url.set("https://github.com/yourusername/weather-sdk")
                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
            }
        }
    }
}

