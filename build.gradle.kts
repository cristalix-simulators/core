plugins {
    java
    `java-library`
    `maven-publish`
}

val publishedModules = listOf(
    "commons",
    "tower-payload",
    "base-service",
    "mod-core",
    "plugin",
    "mod",
    "event-plugin",
    "aura:aura-commons",
    "aura:aura-mod",
//    "aura:aura-plugin",
    "pet:pet-commons",
    "pet:pet-mod",
//    "pet:pet-plugin",
)

allprojects {
    group = "dev.matswuuu.simulator"
    version = "1.0.2-SNAPSHOT"

    configurations.configureEach {
        resolutionStrategy {
            cacheChangingModulesFor(0, "seconds")
        }
    }
}

subprojects {
    apply {
        plugin("java")
        plugin("java-library")
        plugin("maven-publish")
    }

    java {
        withSourcesJar()
        withJavadocJar()
    }

    repositories {
        mavenLocal()
        mavenCentral()
        maven {
            url = uri("https://repo.c7x.dev/repository/maven-public")
            credentials {
                username = getValue("REPO_USERNAME")
                password = getValue("REPO_PASSWORD")
            }
        }
        maven {
            url = uri("https://repo.c7x.dev/repository/maven-snapshots")
            credentials {
                username = getValue("REPO_USERNAME")
                password = getValue("REPO_PASSWORD")
            }
        }
    }

    dependencies {
        compileOnly(rootProject.libs.lombok)
        annotationProcessor(rootProject.libs.lombok)
    }

    tasks {
        compileJava {
            options.compilerArgs.add("-Xlint:-options")
        }

        withType<Javadoc> {
            isFailOnError = false
            configureEach {
                (options as StandardJavadocDocletOptions).apply {
                    addBooleanOption("Xdoclint:none", true)
                }
            }
        }

        publishing {
            publications {
                create<MavenPublication>("project") {
                    artifactId = project.path.substringAfterLast(":")
                    from(project.components["java"])
                }
            }
            repositories {
                mavenLocal()
                maven {
                    val repo = if (version.toString().contains("SNAPSHOT")) "maven-snapshots" else "maven-releases"
                    url = uri("https://repo.c7x.dev/repository/$repo")
                    name = "cristalix"
                    credentials {
                        username = getValue("REPO_USERNAME")
                        password = getValue("REPO_PASSWORD")
                    }
                }
            }
        }
    }
}

fun getValue(key: String): String {
    val keys = providers.gradleProperty(key)
        .map { it.split(",") }.get()
    return keys.firstNotNullOfOrNull {
        key -> System.getenv(key) ?: findProperty(key) as? String
    } ?: throw IllegalArgumentException("Value not found for keys: $keys")
}

tasks {
    register("publishModulesToMavenLocal") {
        group = "publishing"
        description = "Publishes modules to Maven Local."
        dependsOn(publishedModules.map { ":$it:publishToMavenLocal" })
    }
    register("publishModules") {
        group = "publishing"
        description = "Publishes modules to all configured repositories."
        dependsOn(publishedModules.map { ":$it:publish" })
    }
}
