java {
    targetCompatibility = JavaVersion.VERSION_1_8
    sourceCompatibility = JavaVersion.VERSION_1_8
    toolchain {
        languageVersion = JavaLanguageVersion.of(8)
    }
}

dependencies {
    implementation(project(":commons"))
    implementation(project(":mod"))
    implementation(project(":aura:aura-commons"))
    implementation(libs.enginex)
}
