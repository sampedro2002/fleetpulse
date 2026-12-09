pluginManagement {
    includeBuild("build-logic")
}

rootProject.name = "fleetpulse"

listOf("backend/services", "backend/libs").forEach { parent ->
    file(parent).listFiles()
        ?.filter { it.isDirectory && it.resolve("build.gradle.kts").exists() }
        ?.sortedBy { it.name }
        ?.forEach { include(":" + it.relativeTo(rootDir).invariantSeparatorsPath.replace('/', ':')) }
}
