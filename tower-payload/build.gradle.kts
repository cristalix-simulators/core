java {
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    compileOnlyApi(rootProject.libs.config.core)
    api("com.google.code.gson:gson:2.14.0")
    api("net.md-5:bungeecord-chat:1.12")
    compileOnly("ru.cristalix.core:common:1.15.19")

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}
