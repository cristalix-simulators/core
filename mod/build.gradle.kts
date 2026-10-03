java {
    targetCompatibility = JavaVersion.VERSION_1_8
    sourceCompatibility = JavaVersion.VERSION_1_8
    toolchain {
        languageVersion = JavaLanguageVersion.of(8)
    }
}

dependencies {
    api(project(":commons"))
    api(project(":mod-core"))

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    // EngineX reaches Gson on the compile classpath through message:mod, but only as `provided`, so it
    // is absent from the test runtime classpath and QuestHudStateTest dies on JsonElement. The engine
    // itself supplies Gson at runtime, so this stays test-only. Keep this version in sync with
    // tower-payload/build.gradle.kts: one Gson across the repo.
    testImplementation("com.google.code.gson:gson:2.14.0")
    // EngineX declares clientapi in its api variant only, so it reaches testCompileClasspath and not
    // testRuntimeClasspath: QuestListElementTest can compile against QuestMenu but loading it dies on
    // ScreenDrawHandler. The real client supplies these classes at runtime, so this stays test-only.
    // Keep this version in sync with the clientapi EngineX itself declares, currently 3.3.1.
    testRuntimeOnly("ru.cristalix.client:clientapi:3.3.1")
}

tasks.test {
    useJUnitPlatform()
}
