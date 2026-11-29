package com.yori3o.boss_checklist.common.mixin;


import com.yori3o.boss_checklist.common.config.DynamicConfigHandler;
import com.yori3o.boss_checklist.common.server.ServerStorage;
import com.yori3o.boss_checklist.common.server.data.BossChecklistJsonDataSaver;
import com.yori3o.boss_checklist.common.util.LoggerUtil;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;
import net.minecraft.world.level.storage.LevelResource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.io.File;


/**
 * This mixin saves all server data when Minecraft saves chunks, entities, etc.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {


    @Inject(
        method = "save", 
        at = @At(value = "TAIL")
    )
    private void saveBossChecklistData(ProgressListener progressListener, boolean bl, boolean bl2, CallbackInfo ci) {
        if (!bl2 && ServerStorage.needsSaving) {
            File worldDir = ((ServerLevel)(Object)this).getServer().getWorldPath(LevelResource.ROOT).toFile();
            saveData(worldDir);

        }
    }

    private void saveData(File worldDir) {
        try {
            BossChecklistJsonDataSaver.saveDefeatedBosses(worldDir, ServerStorage.defeatedBossesAndTheirKillers);
            BossChecklistJsonDataSaver.saveLatestBossBattles(worldDir, ServerStorage.serverBossAttempts);
            if (DynamicConfigHandler.server().statisticsEnabled) {
                BossChecklistJsonDataSaver.saveGlobalStatistics(worldDir, ServerStorage.playerDamages);
            }
            ServerStorage.needsSaving = false;
        } catch (Exception e) {
            LoggerUtil.errorWithException("Unexpected error while saving data to world folder: ", e);
        }
        
    }

}
