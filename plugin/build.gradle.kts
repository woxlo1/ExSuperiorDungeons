plugins {
    id("exsuperiordungeons.java-conventions")
    id("exsuperiordungeons.test-conventions")
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

dependencies {
    implementation(project(":api"))
    implementation(project(":core"))
    implementation(project(":platform"))
    implementation(project(":platform-paper"))
    compileOnly(libs.paper.api)
    testImplementation(libs.paper.api)
}

tasks.processResources {
    filesMatching("plugin.yml") {
        expand(mapOf("version" to project.version.toString()))
    }
}

tasks.jar {
    archiveClassifier.set("plain")
}

tasks.assemble {
    dependsOn(tasks.shadowJar)
}

tasks.shadowJar {
    archiveClassifier.set("")
    // Only project modules are bundled; Paper supplies Adventure, MiniMessage and the API.
}
