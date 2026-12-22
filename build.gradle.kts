plugins {
    java
}

group = "com.noctiro"
version = "0.3.0"
val pluginAuthor = "noctiro"
description = "Masks exact ping values in Minecraft's player list to reduce the risk of latency-based geolocation attacks."

repositories {
    // Resolve only the declared API JARs. Each platform supplies its own runtime dependencies.
    withType<MavenArtifactRepository>().configureEach {
        metadataSources { artifact() }
    }

    mavenCentral {
        content {
            includeGroup("com.google.inject")
            includeGroup("net.kyori")
            includeGroup("net.md-5")
        }
    }
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/") {
        name = "Spigot"
        content { includeGroup("org.spigotmc") }
    }
    maven("https://maven.fabricmc.net/") {
        name = "Fabric"
        content { includeGroup("net.fabricmc") }
    }
    maven("https://repo.spongepowered.org/repository/maven-public/") {
        name = "Sponge"
        content { includeGroup("org.spongepowered") }
    }
    maven("https://repo.papermc.io/repository/maven-public/") {
        name = "PaperMC"
        content { includeGroup("com.velocitypowered") }
    }
    maven("https://repo.codemc.io/repository/maven-releases/") {
        name = "CodeMC"
        content { includeGroup("com.github.retrooper") }
    }
}

dependencies {
    compileOnly("org.spigotmc:spigot-api:1.8.8-R0.1-20160221.082514-43")
    compileOnly("net.fabricmc:fabric-loader:0.16.14")
    compileOnly("org.spongepowered:spongeapi:12.0.0")
    compileOnly("org.spongepowered:plugin-spi:0.4.0")
    compileOnly("net.kyori:adventure-api:4.26.1") // Sponge's Server extends ForwardingAudience.

    compileOnly("net.md-5:bungeecord-api:1.21-R0.1")
    compileOnly("com.velocitypowered:velocity-api:3.4.0-20260121.190037-118")

    compileOnly("com.google.inject:guice:5.1.0")
    compileOnly("com.github.retrooper:packetevents-api:2.14.0")
}

tasks.compileJava {
    options.encoding = "UTF-8"
    options.release.set(8)
    options.compilerArgs.add("-Xlint:-options") // Java 8 is intentional for legacy servers.
}

tasks.processResources {
    val metadata = mapOf(
        "version" to project.version.toString(),
        "author" to pluginAuthor,
        "description" to requireNotNull(project.description)
    )
    val descriptors = listOf(
        "plugin.yml",
        "paper-plugin.yml",
        "fabric.mod.json",
        "META-INF/sponge_plugins.json",
        "bungee.yml",
        "velocity-plugin.json"
    )

    filteringCharset = "UTF-8"
    inputs.properties(metadata)
    filesMatching(descriptors) {
        expand(metadata)
    }
}

tasks.jar {
    from("LICENSE") { into("META-INF") }
}
