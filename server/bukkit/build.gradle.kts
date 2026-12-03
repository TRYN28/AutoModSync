dependencies {
    implementation(project(":server:server-common"))
    compileOnly("io.papermc.paper:paper-api:1.20.4-R0.1-SNAPSHOT")
}

tasks.register<Jar>("fatJar") {
    archiveBaseName.set("AutoModSync-Server-Bukkit-Hybrid")
    archiveClassifier.set("universal")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({
        configurations.runtimeClasspath.get().filter { it.name.endsWith(".jar") }.map { zipTree(it) }
    })
}
