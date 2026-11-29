//? if fabric {
package com.yori3o.boss_checklist.impl;


import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.api.EnvType;

import java.nio.file.Path;
import java.util.Optional;



public class PlatformUtil {

    
    public static boolean isModLoaded(String id) {
        return FabricLoader.getInstance().isModLoaded(id);
    }

    public static Path getConfigDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    public static Path getGameDir() {
        return FabricLoader.getInstance().getGameDir();
    }

    public static boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    public static String getVerison(String modId) {
        Optional<ModContainer> modContainer = FabricLoader.getInstance().getModContainer(modId);

        if (modContainer.isPresent()) {
            return modContainer.get().getMetadata().getVersion().getFriendlyString();
        }
        return null;
    }

    public static String getModName(String modId) {
        Optional<ModContainer> modContainer = FabricLoader.getInstance().getModContainer(modId);

        if (modContainer.isPresent()) {
            return modContainer.get().getMetadata().getName();
        }
        return null;
    }
    
    public static boolean isFabric() {
        return true;
    }

}
//?} else {
//package com.yori3o.boss_checklist.impl;
//
//
//import net.neoforged.api.distmarker.Dist;
//import net.neoforged.fml.ModList;
//import net.neoforged.fml.loading.FMLEnvironment;
//import net.neoforged.fml.loading.FMLPaths;
//
//import java.nio.file.Path;
//
//
//
//public class PlatformUtil {
//
//
//    public static boolean isModLoaded(String id) {
//        return ModList.get().isLoaded(id);
//    }
//
//    public static Path getConfigDir() {
//        return FMLPaths.CONFIGDIR.get();
//    }
//
//    public static Path getGameDir() {
//        return FMLPaths.GAMEDIR.get();
//    }
//
//    public static boolean isClient() {
//        return FMLEnvironment.getDist() == Dist.CLIENT;
//    }
//
//    public static String getVerison(String modId) {
//        return ModList.get()
//                .getModContainerById(modId)
//                .map(container -> container.getModInfo().getVersion().toString())
//                .orElse(null);
//    }
//
//    public static String getModName(String modId) {
//        return ModList.get()
//                .getModContainerById(modId)
//                .map(container -> container.getModInfo().getDisplayName())
//                .orElse(null);
//    }
//
//    public static boolean isFabric() {
//        return false;
//    }
//
//}
//?}
