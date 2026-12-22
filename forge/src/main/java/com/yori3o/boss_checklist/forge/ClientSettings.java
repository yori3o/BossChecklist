package com.yori3o.boss_checklist.forge;

import com.yori3o.boss_checklist.telemetry.TelemetryOptions;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

final class ClientSettings {
    static void register() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
            () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> TelemetryOptions.create(parent)));
    }
}
