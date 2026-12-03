dependencies {
    api(project(":common"))
}

tasks.register<Jar>("fatJar") {
    archiveBaseName.set("AutoModSync-Standalone-Client")
    archiveClassifier.set("universal")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    manifest {
        attributes["Main-Class"] = "com.automodsync.client.AutoModSyncLauncherMain"
    }
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({
        configurations.runtimeClasspath.get().filter { it.name.endsWith(".jar") }.map { zipTree(it) }
    })
}
