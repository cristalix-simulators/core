plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
rootProject.name = "simulator-core"

include(
    "commons",
    "tower-payload",
    "base-service",

    "plugin",

    "mod-core",
    "mod",

    "event-plugin",
    "event-service",
    "booster-service",
    "bot-service",
    "simulator-service",
    "storage-service",

    "aura:commons",
    "aura:mod",
    "aura:plugin",

    "pet:commons",
    "pet:mod",
    "pet:plugin",
)

project(":aura:commons").name = "aura-commons"
project(":aura:mod").name = "aura-mod"
project(":aura:plugin").name = "aura-plugin"

project(":pet:commons").name = "pet-commons"
project(":pet:mod").name = "pet-mod"
project(":pet:plugin").name = "pet-plugin"

include("queue-plugin")