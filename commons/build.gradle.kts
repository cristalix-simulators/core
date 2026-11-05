java {
    targetCompatibility = JavaVersion.VERSION_1_8
    sourceCompatibility = JavaVersion.VERSION_1_8
    toolchain {
        languageVersion = JavaLanguageVersion.of(8)
    }
}

dependencies {
    compileOnly(rootProject.libs.jakarta.validation.api)
    // Only for @SerializedName on the wire DTOs; the mod supplies Gson at runtime.
    compileOnly("com.google.code.gson:gson:2.14.0")

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    // The payload round-trip tests serialize the wire DTOs the way the server emits them. Test-only:
    // the published artifact stays Gson-free, and the server/mod supply Gson at runtime.
    // Keep this version in sync with tower-payload/build.gradle.kts: one Gson across the repo, or a
    // payload can encode on the server and decode differently on the client.
    testImplementation("com.google.code.gson:gson:2.14.0")
}

tasks.test {
    useJUnitPlatform()
}
