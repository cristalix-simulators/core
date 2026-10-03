java {
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

sourceSets {
    create("jmh") {
        java.srcDir("src/jmh/java")
        // The benchmark drives the StatHolder implementations from the test source set and
        // touches Stat/FlatStat/BigNumber, which live in commons, so it needs the test
        // classpath (main output + every project dependency) plus the test output itself.
        // Plainly "main.output + test.output" is not enough: commons is a dependency, not a
        // plugin source set.
        compileClasspath += sourceSets.test.get().compileClasspath + sourceSets.test.get().output
        runtimeClasspath += sourceSets.test.get().runtimeClasspath + sourceSets.main.get().output
    }
}

configurations {
    create("jmh")
}

dependencies {
    api(project(":commons"))
    api(project(":tower-payload"))
    api(project(":pet:pet-commons"))
//    api(project(":aura:aura-plugin"))
    api(project(":aura:aura-commons"))
    api(rootProject.libs.config.core)
    api(rootProject.libs.config.bukkit)
    api(rootProject.libs.config.wada)
    api(rootProject.libs.config.wada.addons)
    api(rootProject.libs.world)
    api(rootProject.libs.message.plugin)
    api(rootProject.libs.fakeentity.plugin)

    compileOnlyApi(rootProject.libs.diamondpaper)
    compileOnlyApi(rootProject.libs.bukkit.api)
    api(rootProject.libs.wada)
    api(rootProject.libs.wada.addons)

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly("it.unimi.dsi:fastutil:8.5.18")
    // Log4j2 is provided by the server at runtime, and compileOnlyApi does not reach the test runtime
    // classpath. Only the logging config test needs it, and only two artifacts: isTransitive keeps
    // the rest of the log4j graph (and the 62 MB server jar) off the test classpath.
    testImplementation(rootProject.libs.log4j.api) { isTransitive = false }
    testImplementation(rootProject.libs.log4j.core) { isTransitive = false }
    // bukkit-api is a fat jar that bundles a pre-2.12 com.fasterxml.jackson.annotation (no
    // JsonFormat$Shape.POJO). On the test runtime classpath it shadows jackson-annotations and
    // breaks every jackson test with NoSuchFieldError. Do not re-add it — and do not go looking for
    // a non-shaded replacement, because there is not one to find: bukkit-api 1.17.0 contains no
    // org/bukkit entries at all (1153 com/fasterxml ones instead), so it cannot supply the server api
    // in any variant. The only artifact that has org/bukkit is gg.cristalix:diamondpaper, which is
    // the 62 MB server jar, and the exclude below is what keeps it off the test classpath.

    "jmhImplementation"(sourceSets.test.get().output)
    "jmhImplementation"("org.openjdk.jmh:jmh-core:1.37")
    "jmhAnnotationProcessor"("org.openjdk.jmh:jmh-generator-annprocess:1.37")
}

tasks {
    test {
        useJUnitPlatform()
        // Gradle offers every class in the test output to JUnit, nested ones included, and JUnit
        // reflects over a candidate's entire method list before deciding it holds no tests. For
        // QuestTestFixture$TestPlayer that resolves SimulatorPlayer#getPlayer, whose org.bukkit return
        // type only the server supplies, so discovery aborts for the whole suite with a
        // NoClassDefFoundError. Scaffolding is not a test class, so it is excluded rather than
        // dragging the 62 MB server jar onto the test classpath. Nothing the quest suites exercise
        // calls getPlayer(), so execution itself needs no Bukkit. A top-level SimulatorPlayer
        // subclass would need the same exclusion.
        exclude("**/QuestTestFixture*")
    }
    jar {
        dependsOn(configurations.runtimeClasspath)
    }
    register<JavaExec>("jmh") {
        classpath = sourceSets["jmh"].runtimeClasspath
        mainClass.set("org.openjdk.jmh.Main")
    }
}
