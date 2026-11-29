package com.yori3o.boss_checklist.common;


import java.nio.file.Path;

import com.yori3o.boss_checklist.common.client.data.OverrideManager;
import com.yori3o.boss_checklist.common.command.SetDefeatedCommand;
import com.yori3o.boss_checklist.common.compat.Compats;
import com.yori3o.boss_checklist.common.util.BossChecklistDataMigrator;
import com.yori3o.boss_checklist.impl.PlatformUtil;



public class BossChecklist {

    
    public static final String MOD_ID = "boss_checklist";
    public static final String BUILD_TARGET = /*$ target*/ "26.3-fabric";

    public static final Path CONFIG_FOLDER = PlatformUtil.getConfigDir().resolve("boss_checklist");


    public void init() {
        BossChecklistDataMigrator.migrateConfigFiles();
        BossChecklistDataMigrator.migrateOverrideFiles();

        OverrideManager.loadOverrides();

        com.yori3o.boss_checklist.common.sound.SoundRegistry.register();

        SetDefeatedCommand.register();

        Compats.checkLoadedMods();

    }
}
