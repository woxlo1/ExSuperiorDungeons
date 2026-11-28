plugins {
    id("exsuperiordungeons.java-conventions")
}

dependencies {
    // Paper supplies these at runtime; compile against the floor version only.
    compileOnly(platform(libs.adventure.bom))
    compileOnly(libs.adventure.api)
    compileOnly(libs.adventure.text.minimessage)

    testImplementation(platform(libs.adventure.bom))
    testImplementation(libs.adventure.api)
    testImplementation(libs.adventure.text.minimessage)
    testImplementation(libs.adventure.text.serializer.plain)
}
