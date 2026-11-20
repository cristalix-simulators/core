java {
    targetCompatibility = JavaVersion.VERSION_1_8
    sourceCompatibility = JavaVersion.VERSION_1_8
    toolchain {
        languageVersion = JavaLanguageVersion.of(8)
    }
}

dependencies {
    implementation(project(":commons"))
    compileOnly(rootProject.libs.jakarta.validation.api)
    compileOnly("com.google.code.gson:gson:2.14.0")
}
