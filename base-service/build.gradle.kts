java {
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    api(project(":tower-payload"))
    api("ru.cristalix.core:microservice:1.15.19")
    api(rootProject.libs.config.core)

    api("tools.jackson.dataformat:jackson-dataformat-yaml:3.2.2")

    api("org.apache.logging.log4j:log4j-core:2.26.1")
    api("org.apache.logging.log4j:log4j-slf4j2-impl:2.26.1")

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}
