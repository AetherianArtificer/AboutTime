plugins {
    `java-library`
    id("net.neoforged.moddev") version "2.0.147"
}

stonecutter {
    constants {
        put("neoforge", true)
        put("forge", false)
    }
}

version = "${property("mod_version")}+${stonecutter.current.version}"
group = property("mod_group") as String
base.archivesName.set("abouttime")

java.toolchain.languageVersion.set(JavaLanguageVersion.of(21))

neoForge {
    version = property("neoforge_version").toString()

    runs {
        register("client") {
            client()
            gameDirectory = rootProject.file("run")
        }
        register("server") {
            server()
            gameDirectory = rootProject.file("run")
        }
        // Straight into a new world with Switchboard's setup wizard: Switchboard makes one from the title screen.
        register("wizard") {
            client()
            gameDirectory = rootProject.file("run")
            systemProperty("switchboard.autoworld", "true")
        }
        // Makes a new world and walks the wizard by itself next to Switchboard's stand-in stages, saves
        // run/screenshots/switchboard-*.png and quits, the way Switchboard's own runDemoShots does.
        // -PwizardDemo=false walks About Time alone.
        register("wizardShots") {
            client()
            gameDirectory = rootProject.file("run")
            systemProperty("switchboard.demo", providers.gradleProperty("wizardDemo").orElse("true").get())
            systemProperty("switchboard.shots", "true")
        }
    }

    mods {
        register(property("mod_id") as String) {
            sourceSet(sourceSets.main.get())
        }
    }
}

repositories {
    maven {
        url = uri("https://www.cursemaven.com")
        content { includeGroup("curse.maven") }
    }
    maven {
        name = "BlameJared"
        url = uri("https://maven.blamejared.com/")
        content { includeGroup("mezz.jei") }
    }
    mavenCentral()
    // Local jars (Switchboard) resolved by name so jarJar can embed them.
    flatDir { dirs(rootProject.file("libs")) }
}

// Switchboard world-setup wizard: compile against its API and bundle the full jar via jarJar
// (resolved from libs/).
val switchboardVersion = providers.gradleProperty("switchboard_version").get()

dependencies {
    // Jade plugin API (runtime optional; plugin class is only loaded by Jade's scan).
    compileOnly("curse.maven:jade-324717:8591319")
    // JEI plugin API (runtime optional; plugin class is only loaded by JEI's scan).
    compileOnly("mezz.jei:jei-1.21.1-neoforge-api:19.21.2.313")
    compileOnly("com.aetherianartificer:switchboard-api:$switchboardVersion+1.21.1-v1")
    implementation(jarJar("com.aetherianartificer:switchboard:$switchboardVersion+1.21.1")!!)

    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation(files(sourceSets.main.get().compileClasspath))
}

layout.buildDirectory.set(file("${rootProject.projectDir}/.cache/abouttime-build-1.21.1-neoforge"))

tasks.withType<ProcessResources> {
    val replaceProperties = mapOf(
        "version" to project.version,
        "switchboard_version" to switchboardVersion
    )
    inputs.properties(replaceProperties)
    filesMatching(listOf("META-INF/neoforge.mods.toml")) {
        expand(replaceProperties)
    }
    exclude("META-INF/mods.toml")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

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
