dependencies {
    implementation(project(":client"))
    compileOnly("cpw.mods:modlauncher:10.0.9")
}

tasks.register<Jar>("fatJar") {
    archiveBaseName.set("AutoModSync-NeoForge")
    archiveClassifier.set("universal")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({
        configurations.runtimeClasspath.get().filter { it.name.endsWith(".jar") }.map { zipTree(it) }
    })
}
