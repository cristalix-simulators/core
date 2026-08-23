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
}

tasks {
    jar {
        dependsOn(":commons:jar")
        dependsOn(":tower-payload:jar")
    }
}