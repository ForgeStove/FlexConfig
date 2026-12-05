plugins {
	idea
	id("me.modmuss50.mod-publish-plugin")
	id("fabric-loom") version "1.10.5" // https://maven.fabricmc.net/fabric-loom/fabric-loom.gradle.plugin/maven-metadata.xml
}
idea.module.excludeDirs.add(file("run"))
configure("fabric")
loom {
	runs {
		named("client") {
			client()
			configName = "fabric - Client"
			appendProjectPathToConfigName.set(false)
		}
		named("server") {
			server()
			runDir = "run/server"
			configName = "fabric - Server"
			appendProjectPathToConfigName.set(false)
		}
		configureEach {
			ideConfigGenerated(true)
			vmArgs("-XX:+AllowEnhancedClassRedefinition", "-XX:+IgnoreUnrecognizedVMOptions")
		}
	}
	mods { create(p("modId")) { sourceSet("main") } }
}
dependencies {
	minecraft("com.mojang:minecraft:${p("mcVersion")}")
	@Suppress("UnstableApiUsage") mappings(loom.layered {
		officialMojangMappings()
		parchment("org.parchmentmc.data:parchment-${p("mcVersion")}:${p("parchmentVersion")}@zip")
	})
	modImplementation("net.fabricmc:fabric-loader:${p("fabricLoaderVersion")}")
	modImplementation("net.fabricmc.fabric-api:fabric-api:${p("fabricApiVersion")}+${p("mcVersion")}")
	fun impleclude(string: String) {
		implementation(string)?.let { include(it) }
	}
	impleclude("com.electronwill.night-config:core:${p("nightConfigVersion")}")
	impleclude("com.electronwill.night-config:toml:${p("nightConfigVersion")}")
	modImplementation("com.terraformersmc:modmenu:${p("modmenuVersion")}")
}
repositories {
	maven("https://maven.fabricmc.net")
	maven("https://maven.terraformersmc.com/releases")
	maven("https://maven.parchmentmc.org")
}
