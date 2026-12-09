plugins {
    `java-library`
    id("net.minecraftforge.gradle") version "[6.0,6.2)"
}

stonecutter {
    constants {
        put("neoforge", false)
        put("forge", true)
    }
}

version = "${property("mod_version")}+${stonecutter.current.version}"
group = property("mod_group") as String
base.archivesName.set("abouttime")

java.toolchain.languageVersion.set(JavaLanguageVersion.of(17))

minecraft {
    mappings("official", "1.20.1")

    runs {
        create("client") {
            workingDirectory(project.file("run"))
            property("forge.logging.markers", "REGISTRIES")
            property("forge.logging.console.level", "debug")
            mods {
                create(property("mod_id") as String) {
                    source(sourceSets.main.get())
                }
            }
        }
        create("server") {
            workingDirectory(project.file("run"))
            property("forge.logging.markers", "REGISTRIES")
            property("forge.logging.console.level", "debug")
            mods {
                create(property("mod_id") as String) {
                    source(sourceSets.main.get())
                }
            }
        }
    }
}

repositories {
    maven("https://www.cursemaven.com") { content { includeGroup("curse.maven") } }
    maven("https://maven.blamejared.com/") { content { includeGroup("mezz.jei") } }
    mavenCentral()
    // Local jars (Switchboard) resolved by name so ForgeGradle can remap and jarJar can embed them.
    flatDir { dirs(rootProject.file("libs")) }
}

jarJar.enable()

dependencies {
    "minecraft"("net.minecraftforge:forge:1.20.1-47.3.0")
    // Jade plugin API (runtime optional; plugin class is only loaded by Jade's scan).
    compileOnly(fg.deobf("curse.maven:jade-324717:6271651"))
    // JEI plugin API (runtime optional; plugin class is only loaded by JEI's scan).
    compileOnly(fg.deobf("mezz.jei:jei-1.20.1-common-api:15.20.0.106"))
    compileOnly(fg.deobf("mezz.jei:jei-1.20.1-forge-api:15.20.0.106"))
    // Switchboard, the shared world-setup wizard: compile against its API, run and bundle the full jar.
    val switchboardVersion = property("switchboard_version") as String
    compileOnly("com.aetherianartificer:switchboard-api:$switchboardVersion+1.20.1-v1")
    implementation(fg.deobf("com.aetherianartificer:switchboard:$switchboardVersion+1.20.1"))
    "jarJar"("com.aetherianartificer:switchboard:$switchboardVersion+1.20.1") {
        jarJar.ranged(this, "[$switchboardVersion,)")
    }

    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation(files(sourceSets.main.get().compileClasspath))
}

layout.buildDirectory.set(file("${rootProject.projectDir}/.cache/abouttime-build-1.20.1-forge"))

tasks.withType<ProcessResources> {
    val replaceProperties = mapOf(
        "version" to project.version,
        "switchboard_version" to providers.gradleProperty("switchboard_version").get()
    )
    inputs.properties(replaceProperties)
    filesMatching(listOf("META-INF/mods.toml")) {
        expand(replaceProperties)
    }
    exclude("META-INF/neoforge.mods.toml")
    filesMatching("abouttime.mixins.json") {
        filter { it.replace("JAVA_21", "JAVA_17") }
    }
    filesMatching("pack.mcmeta") {
        filter { it.replace("\"pack_format\": 34", "\"pack_format\": 15") }
    }
    // 1.20.1 uses plural tag/recipe/loot_table directories.
    eachFile {
        if (path.contains("/tags/block/")) path = path.replace("/tags/block/", "/tags/blocks/")
        if (path.contains("/tags/item/")) path = path.replace("/tags/item/", "/tags/items/")
        if (path.contains("/recipe/")) path = path.replace("/recipe/", "/recipes/")
        if (path.contains("/advancement/")) path = path.replace("/advancement/", "/advancements/")
        if (path.contains("/loot_table/")) path = path.replace("/loot_table/", "/loot_tables/")
    }
    filesMatching("data/*/recipe/*.json") {
        filter { it.replace("\"id\":", "\"item\":") }
    }
    filesMatching("data/*/advancement/**/*.json") {
        filter { it.replace("\"id\":", "\"item\":") }
    }
}

tasks.withType<JavaCompile> { options.encoding = "UTF-8" }

tasks.withType<Test> {
    useJUnitPlatform()
    systemProperty("abouttime.classes", sourceSets.main.get().output.classesDirs.asPath)
}

// The public API alone, for third-party mods to compile against (compileOnly, never shipped).
tasks.register<Jar>("apiJar") {
    group = "build"
    description = "Packages only com.aetherianartificer.abouttime.api.v1 for consumers to compile against."
    archiveBaseName.set("abouttime-api")
    archiveClassifier.set("v1")
    from(sourceSets.main.get().output) { include("com/aetherianartificer/abouttime/api/v1/**") }
    from(sourceSets.main.get().allSource) { include("com/aetherianartificer/abouttime/api/v1/**") }
    dependsOn(tasks.named("classes"))
}

tasks.named<Jar>("jar") {
    // The plain jar stays available for diagnostics; the distribution is the unclassified jarJar
    // artifact below, which embeds Switchboard.
    archiveClassifier.set("slim")
    manifest {
        attributes(
            "MixinConfigs" to "abouttime.mixins.json"
        )
    }
    finalizedBy("reobfJar")
}

tasks.named<Jar>("jarJar") {
    archiveClassifier.set("")
    manifest {
        attributes(
            "MixinConfigs" to "abouttime.mixins.json"
        )
    }
    finalizedBy("reobfJarJar")
}
