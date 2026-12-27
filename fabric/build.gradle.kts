plugins {
	idea
	id("me.modmuss50.mod-publish-plugin")
	id("net.fabricmc.fabric-loom") version "1.20.2" // https://maven.fabricmc.net/net/fabricmc/fabric-loom/net.fabricmc.fabric-loom.gradle.plugin/maven-metadata.xml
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
	implementation("net.fabricmc:fabric-loader:${p("fabricLoaderVersion")}")
	implementation("net.fabricmc.fabric-api:fabric-api:${p("fabricApiVersion")}+${p("mcVersion")}")
	implementation("com.terraformersmc:modmenu:${p("modmenuVersion")}")
}
repositories {
	maven("https://maven.fabricmc.net")
	maven("https://maven.terraformersmc.com/releases")
}
