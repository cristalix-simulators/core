import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

plugins {
    id("org.hidetake.ssh") version "2.12.0"
    id("com.gradleup.shadow") version "9.2.2"
}

apply {
    from("${rootProject.projectDir}/deployment.gradle")
}

ext {
    set("sourcePath", "${name}-${version}.jar")
    set("outputPath", "queue-server/plugin/queue-plugin.jar")
}

val shadedJarName = ext.get("sourcePath") as String

// Namespace for everything the plugin shades in. Kept as a literal rather than derived from
// project.group so renaming the maven coordinate cannot silently change the on-disk layout.
val libPrefix = "dev.matswuuu.simulator.lib"

java {
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    implementation(project(":plugin"))

    // QueueWorldDragonFightTest parses the shipped paper.yml. Resolving it transitively through
    // :plugin would leave the test one dependency drop away from an unresolved-symbol error.
    testImplementation("tools.jackson.dataformat:jackson-dataformat-yaml:3.2.2")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks {
    named<ShadowJar>("shadowJar") {
        // deployment.gradle uploads build/libs/${sourcePath} and docker/plugin/Dockerfile copies
        // build/libs/*.jar to plugins/app-plugin.jar, so the shaded jar keeps the plain name.
        archiveFileName.set(shadedJarName)
        archiveClassifier.set("")

        // Shadow's own KDoc (ShadowJar.kt, "duplicatesStrategy" setter) states that
        // ServiceFileTransformer does not work while the strategy is the default EXCLUDE: duplicate
        // resource files are dropped before the transformer sees them. That would silently lose
        // jackson-dataformat-yaml's YAMLMapper / YAMLFactory providers to jackson-databind's
        // JsonMapper / JsonFactory. Setting the strategy task-wide instead is not an option - it
        // yields ~1300 duplicate zip entries, .class files included.
        //
        // Declared as a local, not a script-level val: a filesMatching() spec is serialised into the
        // task, and a script-level reference there breaks the configuration cache.
        val serviceFileStrategy = DuplicatesStrategy.INCLUDE
        filesMatching("META-INF/services/**") {
            duplicatesStrategy = serviceFileStrategy
        }
        mergeServiceFiles()

        // A filesMatching() child spec's duplicatesStrategy is not part of shadowJar's up-to-date
        // fingerprint, so editing it leaves the task UP-TO-DATE and serves a stale jar from the
        // build cache. Declaring the value as an input makes that impossible, and deriving it from
        // the same local keeps the two from drifting apart.
        inputs.property("serviceFileDuplicatesStrategy", serviceFileStrategy.name)

        // The plugin must carry its own jackson, jakarta.validation and hibernate-validator - the
        // DiamondPaper server jar and the CoreAPI plugin provide none of the validation stack, so
        // these copies are the authoritative ones. Relocating pins them to this plugin instead of
        // letting them bind against whatever else lands on the classpath; CoreAPI in particular
        // bundles 1100+ com/fasterxml classes. org.hibernate.validator and com.fasterxml:classmate
        // stay unrelocated and bind against the relocated jakarta.validation from inside this jar.
        relocate("com.fasterxml", "$libPrefix.com.fasterxml")
        relocate("tools.jackson", "$libPrefix.tools.jackson")
        relocate("jakarta", "$libPrefix.jakarta")
    }

    // shadowJar owns ${shadedJarName}; the plain jar stays thin and is what maven publication
    // (components["java"]) publishes. It is kept out of the docker build context via .dockerignore.
    jar {
        archiveClassifier.set("thin")
    }

    test {
        useJUnitPlatform()
        // QueueModuleInitOrderTest reads the module's sources to assert the init ordering; declaring
        // them as inputs keeps the task from staying UP-TO-DATE when only those files change.
        inputs.dir(layout.projectDirectory.dir("src/main/java"))
            .withPropertyName("mainSources")
            .withPathSensitivity(PathSensitivity.RELATIVE)
        // QueueWorldDragonFightTest asserts on the shipped paper.yml for the same reason.
        inputs.dir(layout.projectDirectory.dir("server-config"))
            .withPropertyName("serverConfig")
            .withPathSensitivity(PathSensitivity.RELATIVE)
        // ...and on the docker wiring that decides whether that file reaches the server at all.
        inputs.files(rootProject.layout.projectDirectory.file("docker/plugin/Dockerfile"),
                     rootProject.layout.projectDirectory.file(".dockerignore"))
            .withPropertyName("queueImageAssembly")
        workingDir = layout.projectDirectory.asFile
    }
}
