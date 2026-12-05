plugins {
	idea
	id("me.modmuss50.mod-publish-plugin")
	id("net.neoforged.moddev") version "2.0.148" // https://plugins.gradle.org/m2/net/neoforged/moddev/net.neoforged.moddev.gradle.plugin/maven-metadata.xml
}
configure("neoforge")
neoForge {
	version = p("neoforgeVersion")
	parchment {
		mappingsVersion.set(p("parchmentVersion"))
		minecraftVersion.set(p("mcVersion"))
	}
	runs {
		create("client") {
			client()
			systemProperties.put("terminal.jline", "true")
		}
		create("server") {
			server()
			gameDirectory.set(file("run/server"))
			programArguments.add("--nogui")
		}
		configureEach {
			jvmArguments.add("-XX:+AllowEnhancedClassRedefinition")
			jvmArguments.add("-XX:+IgnoreUnrecognizedVMOptions")
		}
	}
	mods.create(p("modId")) { sourceSet(sourceSets.main.get()) }
}
