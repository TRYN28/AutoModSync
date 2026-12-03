plugins {
    application
}

dependencies {
    implementation(project(":common"))
}

application {
    mainClass.set("com.automodsync.admin.AutoModSyncAdminCLI")
}
