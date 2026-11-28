plugins {
    id("exsuperiordungeons.java-conventions")
}

dependencies {
    api(project(":core"))
    compileOnly(libs.paper.api)
    testImplementation(libs.paper.api)
}
