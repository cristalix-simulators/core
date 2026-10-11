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
    api(project(":pet:pet-commons"))
    implementation(libs.enginex)
}
