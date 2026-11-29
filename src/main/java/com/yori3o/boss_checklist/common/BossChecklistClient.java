package com.yori3o.boss_checklist.common;


import com.yori3o.boss_checklist.common.config.DynamicConfigHandler;
import com.yori3o.boss_checklist.common.util.BossChecklistDataMigrator;
import com.yori3o.boss_checklist.impl.PlatformKeyMappingRegistry;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
//? if >=26.1 {
import net.minecraft.client.KeyMapping.Category;
//? } elif <26.1 {
//?}
import net.minecraft.resources.Identifier;



public class BossChecklistClient {


//? if >=26.1 {
    public static final Category BOSS_CHECKLIST_CATEGORY = Category.register(Identifier.fromNamespaceAndPath("boss_checklist", "checklist"));
//? } elif <26.1 {
//    public static final String BOSS_CHECKLIST_CATEGORY = "category.boss_checklist";
//?}

    public static final KeyMapping OPEN_CHECKLIST = new KeyMapping(
        "key.boss_checklist.open_checklist",
//? if >=26.3 {
        InputConstants.Type.KEYBOARD,
//? } elif <26.3 {
//        InputConstants.Type.KEYSYM,
//?}
        InputConstants.UNKNOWN.getValue(),
        BOSS_CHECKLIST_CATEGORY
    );
    

    public static void initClient() {

        DynamicConfigHandler.loadClient();

        BossChecklistDataMigrator.migrateIfNeeded();
        
        PlatformKeyMappingRegistry.registerKeyMapping(OPEN_CHECKLIST);

    }
}