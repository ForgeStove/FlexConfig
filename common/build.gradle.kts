plugins {
	id("net.neoforged.moddev") version "2.0.148" // https://plugins.gradle.org/m2/net/neoforged/moddev/net.neoforged.moddev.gradle.plugin/maven-metadata.xml
}
version = "${p("mcVersion")}-${p("modVersion")}"
extensions.getByType(BasePluginExtension::class.java).archivesName.set("${p("modId")}-common")
neoForge {
	neoFormVersion = "${p("mcVersion")}-${p("neoFormVersion")}"
	parchment {
		mappingsVersion.set(p("parchmentVersion"))
		minecraftVersion.set(p("mcVersion"))
	}
}
configurations {
	create("commonJava") {
		isCanBeResolved = false
		isCanBeConsumed = true
	}
	create("commonResources") {
		isCanBeResolved = false
		isCanBeConsumed = true
	}
}
dependencies {
	testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}
val mainSourceSet = extensions.getByType(SourceSetContainer::class.java)["main"]
artifacts {
	add("commonJava", mainSourceSet.java.sourceDirectories.singleFile)
	add("commonResources", mainSourceSet.resources.sourceDirectories.singleFile)
}
