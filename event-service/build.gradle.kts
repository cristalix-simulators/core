java {
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    implementation(project(":tower-payload"))
    implementation("ru.cristalix.core:microservice:1.15.19")
    implementation(rootProject.libs.config.core)
    implementation("org.apache.logging.log4j:log4j-core:2.26.1")
    implementation("org.apache.logging.log4j:log4j-slf4j2-impl:2.26.1")
}

configurations.all {
    resolutionStrategy {
        force("com.fasterxml.jackson.core:jackson-annotations:2.17.0")
        force("com.fasterxml.jackson.core:jackson-databind:2.17.0")
        force("com.fasterxml.jackson.core:jackson-core:2.17.0")
    }
}

tasks {
    jar {
        dependsOn(":tower-payload:jar")

        manifest {
            attributes["Main-Class"] = "dev.matswuuu.simulator.Main"
        }
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
        from(configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) })
    }
}