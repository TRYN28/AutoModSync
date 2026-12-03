dependencies {
    testImplementation(project(":common"))
    testImplementation(project(":client"))
    testImplementation(project(":administration"))
    testImplementation(project(":server:server-common"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
