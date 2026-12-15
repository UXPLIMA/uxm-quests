plugins {
    id("uxm.paper-plugin")
}

group = "com.uxplima"
version = project.findProperty("projectVersion")?.toString() ?: "0.0.1-SNAPSHOT"

uxplima {
    slug = "quests"
}

repositories {
    maven("https://maven.playpro.com")
}

dependencies {
    implementation(uxm.uxmlib.common)
    implementation(uxm.uxmlib.command)
    implementation(uxm.uxmlib.gui)
    implementation(uxm.uxmlib.menu)
    implementation(uxm.uxmlib.condition)
    implementation(uxm.uxmlib.integration)
    implementation(uxm.uxmlib.storage)
    implementation(uxm.uxmlib.hud)
    implementation(uxm.uxmlib.bedrock)
    implementation(uxm.uxmlib.packet)
    implementation(uxm.configurate.hocon)
    implementation(uxm.bstats.bukkit)

    compileOnly(libs.coreprotect)
}

tasks.shadowJar {
    manifest { attributes("paperweight-mappings-namespace" to "mojang") }
}
