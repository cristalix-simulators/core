plugins {
    id("org.hidetake.ssh") version "2.12.0"
}

apply {
    from("${rootProject.projectDir}/deployment.gradle")
}

ext {
    set("sourcePath", "${name}-${version}.jar")
    set("outputPath", "event-service/app.jar")
}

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

//    implementation("com.fasterxml.jackson.core:jackson-annotations:3.0-rc5")
//    implementation("com.fasterxml.jackson.core:jackson-annotations:2.22")
    implementation("tools.jackson.dataformat:jackson-dataformat-yaml:3.2.2")
//    implementation("tools.jackson.core:jackson-databind:3.2.2")
//    implementation("tools.jackson.datatype:jackson-datatype-guava:3.2.2")

    implementation("org.apache.logging.log4j:log4j-core:2.26.1")
    implementation("org.apache.logging.log4j:log4j-slf4j2-impl:2.26.1")
}

tasks {
    jar {
        dependsOn(":tower-payload:jar")

        duplicatesStrategy = DuplicatesStrategy.EXCLUDE

        manifest {
            attributes["Main-Class"] = "dev.matswuuu.simulator.Main"
        }
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
        from(sourceSets.main.get().output)
        from(
            configurations.runtimeClasspath.get()
                .filterNot { file -> file.path.contains("ru.cristalix.core") }
                .map { file -> if (file.isDirectory) file else zipTree(file) }
        )
        from(
            configurations.runtimeClasspath.get()
                .filter { it.name.contains("microservice") }
                .map { zipTree(it) }
        ) {
            exclude("com/fasterxml/jackson/**")
        }
    }
}