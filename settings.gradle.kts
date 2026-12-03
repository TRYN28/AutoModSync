rootProject.name = "AutoModSync"

include(
    "common",
    "client",
    "administration",
    "server:common",
    "server:bukkit",
    "loaders:fabric",
    "loaders:quilt",
    "tests"
)
project(":server:common").name = "server-common"
project(":server:bukkit").name = "server-bukkit"
project(":loaders:fabric").name = "loader-fabric"
project(":loaders:quilt").name = "loader-quilt"
