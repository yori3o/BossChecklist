package com.yori3o.boss_checklist.common.event;


import com.yori3o.boss_checklist.common.BossChecklistClient;
import com.yori3o.boss_checklist.common.client.ClientGlobalStatistics;
import com.yori3o.boss_checklist.common.client.data.BossNameCache;
import com.yori3o.boss_checklist.common.client.data.BossDefeatedHandler;
import com.yori3o.boss_checklist.common.client.data.BossProgressStorage;
import com.yori3o.boss_checklist.common.client.data.ClientDataSaver;
import com.yori3o.boss_checklist.common.client.gui.BossChecklistScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;



public class ClientEvents {


    public static boolean openChecklistKeyWasDown = false;


    protected static void updateClientBossDefeatedData() {
        ClientDataSaver.updateWorldKey();
        ClientDataSaver.load();
        BossNameCache.rebuild();
    }


    protected static void clearClientCache() {
        BossDefeatedHandler.anyoneBossKilledOnce = false;
        openChecklistKeyWasDown = false;
        ClientDataSaver.resetWorld();
        ClientGlobalStatistics.deleteStatsData();
        BossProgressStorage.clear();
        BossNameCache.invalidate();
    }


    protected static void checkKeybindPressed() {
        if (Minecraft.getInstance().level == null) {
            openChecklistKeyWasDown = false;
            return;
        }
        boolean down = BossChecklistClient.OPEN_CHECKLIST.isDown();
        if (down && !openChecklistKeyWasDown) {
//? if >=26.2 {
            Minecraft.getInstance().gui.setScreen(new BossChecklistScreen(null));
//? } elif <26.2 {
//            Minecraft.getInstance().setScreen(new BossChecklistScreen(null));
//?}
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        }

        openChecklistKeyWasDown = down;
    }



}
