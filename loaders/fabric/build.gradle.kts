dependencies {
    implementation(project(":client"))
    compileOnly("net.fabricmc:fabric-loader:0.16.10")
}

tasks.register<Jar>("fatJar") {
    archiveBaseName.set("AutoModSync-Fabric")
    archiveClassifier.set("universal")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({
        configurations.runtimeClasspath.get().filter { it.name.endsWith(".jar") }.map { zipTree(it) }
    })
}
