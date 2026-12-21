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
        string(current.parsed >= "26.4") {
            replace("com.mojang.brigadier.arguments.BoolArgumentType", "net.minecraft.commands.arguments.BooleanArgument")
            replace("BoolArgumentType.", "BooleanArgument.")
            replace("net.minecraft.client.renderer.RenderPipelines", "net.minecraft.client.renderer.pipeline.RenderPipelines")
            replace("RenderPipelines.GUI_TEXTURED", "net.minecraft.client.gui.GuiPipeline.TEXTURED")
            replace("Mth.clamp(", "Math.clamp(")
            replace("this.isHoveredOrFocused()", "(this.isHovered() || this.isFocused())")
            replace("new Vector2i(x + 12, y - 4), null, false", "new Vector2i(x + 12, y - 4), null, 0")
            replace("forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F)", "forUI(SoundEvents.BOOK_PAGE_TURN)")
            replace("forUI(SoundRegistry.CHECKMARK_ADDED, 1.0F)", "forUI(net.minecraft.core.Holder.direct(SoundRegistry.CHECKMARK_ADDED))")
            replace("forUI(SoundRegistry.CHECKMARK_DELETED, 1.0F)", "forUI(net.minecraft.core.Holder.direct(SoundRegistry.CHECKMARK_DELETED))")
            replace("prevButton.visible = false;", "prevButton.setVisible(false);")
            replace("prevButton.visible = currentSpread > 0;", "prevButton.setVisible(currentSpread > 0);")
            replace("nextButton.visible = false;", "nextButton.setVisible(false);")
            replace("nextButton.visible = currentSpread < totalSpreads - 1;", "nextButton.setVisible(currentSpread < totalSpreads - 1);")
            replace("mouseHandler.xpos() * Minecraft.getInstance().getWindow().getGuiScaledWidth() / Minecraft.getInstance().getWindow().getScreenWidth()", "mouseHandler.getScaledXPos(Minecraft.getInstance().getWindow())")
            replace("mouseHandler.ypos() * Minecraft.getInstance().getWindow().getGuiScaledHeight() / Minecraft.getInstance().getWindow().getScreenHeight()", "mouseHandler.getScaledYPos(Minecraft.getInstance().getWindow())")
            replace("super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick)", "super.extractRenderState(guiGraphics)")
            replace("super.extractBackground(guiGraphics, mouseX, mouseY, partialTick)", "super.extractBackground(guiGraphics)")
        }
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

val targets = listOf("1.21.1", "26.1", "26.2", "26.3", "26.4")
    .flatMap { version -> listOf("fabric", "neoforge").map { loader -> "$version-$loader" } }
tasks.register("buildAll") {
    group = "build"
    description = "Builds and collects all ten Minecraft/loader variants"
    dependsOn(targets.map { ":$it:buildAndCollect" })
    dependsOn("validateCatalog")
}

tasks.register<Exec>("validateCatalog") {
    group = "verification"
    description = "Strictly validates boss data, translations, textures and server IDs"
    commandLine("python", rootProject.file("tools/validate_catalog.py").absolutePath)
}
