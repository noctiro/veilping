plugins {
    java
}

group = "com.noctiro"
version = "0.2.0"

repositories {
    // Pin the legacy API to an immutable timestamp instead of a moving snapshot.
    ivy {
        name = "Spigot"
        url = uri("https://hub.spigotmc.org/nexus/content/repositories/snapshots/org/spigotmc/")
        patternLayout { artifact("[module]/1.8.8-R0.1-SNAPSHOT/[module]-[revision].[ext]") }
        metadataSources { artifact() }
        content { includeGroup("org.spigotmc") }
    }
    ivy {
        name = "PacketEvents"
        url = uri("https://cdn.modrinth.com/data/HYKaKraK/versions/")
        patternLayout { artifact("[revision]/[module].[ext]") }
        metadataSources { artifact() }
        content { includeGroup("modrinth") }
    }
}

dependencies {
    compileOnly("org.spigotmc:spigot-api:1.8.8-R0.1-20160221.082514-43")
    compileOnly("modrinth:packetevents-spigot-2.12.0:YNJlvBGJ")
}

tasks.compileJava {
    options.release.set(8)
    options.compilerArgs.add("-Xlint:-options") // Java 8 is intentional for legacy servers.
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.processResources {
    val pluginVersion = project.version.toString()
    inputs.property("pluginVersion", pluginVersion)

    filesMatching(listOf("plugin.yml", "paper-plugin.yml")) {
        expand("version" to pluginVersion)
    }
}

tasks.jar {
    from("LICENSE") { into("META-INF") }
}
