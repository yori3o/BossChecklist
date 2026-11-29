plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "26.3-fabric"

// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)

    // Makes version- and loader-specific properties apply from `stoncutter.properties.toml`
    properties {
        tags(version, loader)
    }

    // Adds constants to Stonecutter comments (i.e. for `//? if fabric {...`)
    constants {
        match(loader, "fabric", "neoforge")
    }

    swaps["mod_version"] = "\"${properties.get<String>("mod.version")}\";"
    swaps["minecraft"] = "\"${node.metadata.version}\";"
    swaps["target"] = "\"${current.project}\";"
    constants["release"] = properties.get<String>("mod.id") != "template"
    dependencies["fapi"] = properties.getOrNull<String>("deps.fabric_api") ?: "0"

    replacements {
        string(current.parsed < "26.1") {
            replace("Identifier", "ResourceLocation")
            replace("net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper", "net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper")
            replace("KeyMappingHelper", "KeyBindingHelper")
            replace("registerKeyMapping", "registerKeyBinding")
            replace("PayloadTypeRegistry.clientboundPlay()", "PayloadTypeRegistry.playS2C()")
            replace("PayloadTypeRegistry.serverboundPlay()", "PayloadTypeRegistry.playC2S()")
            replace("FMLEnvironment.getDist()", "FMLEnvironment.dist")
            replace("soundEvent.location()", "soundEvent.getLocation()")
        }
        string(current.parsed < "26.3") {
            replace("InputConstants.Type.KEYBOARD", "InputConstants.Type.KEYSYM")
        }
    }
}

val targets = listOf("1.21.1", "26.1", "26.2", "26.3")
    .flatMap { version -> listOf("fabric", "neoforge").map { loader -> "$version-$loader" } }
tasks.register("buildAll") {
    group = "build"
    description = "Builds and collects all eight Minecraft/loader variants"
    dependsOn(targets.map { ":$it:buildAndCollect" })
    dependsOn("validateCatalog")
}

tasks.register<Exec>("validateCatalog") {
    group = "verification"
    description = "Strictly validates boss data, translations, textures and server IDs"
    commandLine("python", rootProject.file("tools/validate_catalog.py").absolutePath)
}
