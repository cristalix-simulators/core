java {
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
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
    // bukkit-api is a fat jar that bundles a pre-2.12 com.fasterxml.jackson.annotation (no
    // JsonFormat$Shape.POJO). On the test runtime classpath it shadows jackson-annotations and
    // breaks every jackson test with NoSuchFieldError. Do not re-add it; use a non-shaded
    // bukkit artifact if a test ever needs the server api.
}

tasks {
    test {
        useJUnitPlatform()
    }
    jar {
        dependsOn(configurations.runtimeClasspath)
    }
}