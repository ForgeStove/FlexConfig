pluginManagement {
	repositories {
		gradlePluginPortal()
		maven("https://maven.neoforged.net/releases")
		maven("https://maven.fabricmc.net")
	}
}
include(":common", ":neoforge", ":fabric")
