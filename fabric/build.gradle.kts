plugins {
	idea
	id("me.modmuss50.mod-publish-plugin")
	id("fabric-loom") version "1.17.21" // https://maven.fabricmc.net/fabric-loom/fabric-loom.gradle.plugin/maven-metadata.xml
}
configure("fabric")
loom {
	mods {
		create(p("modId")) { sourceSet("main") }
	}
	runs {
		named("client") {
			client()
			displayName.set("fabric - Client")
			appendProjectPathToDisplayName.set(false)
		}
		named("server") {
			server()
			runDirectory.set(file("run/server"))
			displayName.set("fabric - Server")
			appendProjectPathToDisplayName.set(false)
		}
		configureEach {
			generateRunConfig.set(true)
			preferGradleTask.set(false)
			jvmArguments.add("-XX:+AllowEnhancedClassRedefinition")
			jvmArguments.add("-XX:+IgnoreUnrecognizedVMOptions")
		}
	}
}
dependencies {
	minecraft("com.mojang:minecraft:${p("mcVersion")}")
	@Suppress("UnstableApiUsage") mappings(loom.layered {
		officialMojangMappings()
		parchment("org.parchmentmc.data:parchment-${p("mcVersion")}:${p("parchmentVersion")}@zip")
	})
	modImplementation("net.fabricmc:fabric-loader:${p("fabricLoaderVersion")}")
	modImplementation("net.fabricmc.fabric-api:fabric-api:${p("fabricApiVersion")}+${p("mcVersion")}")
	modImplementation("com.terraformersmc:modmenu:${p("modmenuVersion")}")
}
repositories {
	maven("https://maven.fabricmc.net")
	maven("https://maven.terraformersmc.com/releases")
	maven("https://maven.parchmentmc.org")
}
