dependencies {
    implementation(project(":client"))
    compileOnly("org.quiltmc:quilt-loader:0.27.1")
}

tasks.register<Jar>("fatJar") {
    archiveBaseName.set("AutoModSync-Quilt")
    archiveClassifier.set("universal")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({
        configurations.runtimeClasspath.get().filter { it.name.endsWith(".jar") }.map { zipTree(it) }
    })
}
