plugins {
    id("org.hidetake.ssh") version "2.12.0"
}

apply {
    from("${rootProject.projectDir}/deployment.gradle")
}

ext {
    set("sourcePath", "${name}-${version}.jar")
    set("outputPath", "bot-service/app.jar")
}

java {
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    implementation(project(":base-service"))
    implementation("net.dv8tion:JDA:6.5.0")
}

tasks {
    jar {
        dependsOn(configurations.runtimeClasspath)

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
