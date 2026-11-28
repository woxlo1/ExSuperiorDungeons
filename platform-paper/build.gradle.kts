plugins {
    id("exsuperiordungeons.java-conventions")
}

dependencies {
    api(project(":platform"))
    compileOnly(libs.paper.api)
}
