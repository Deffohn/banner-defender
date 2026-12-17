plugins {
    id("com.gradleup.shadow") version "8.3.6"
}

dependencies {
    implementation(project(":adapter-paper"))
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")
}

tasks.shadowJar {
    archiveClassifier.set("")
    archiveBaseName.set("banner-defender")
    mergeServiceFiles()
}

tasks.build {
    dependsOn(tasks.shadowJar)
}

tasks.jar {
    enabled = false
}
