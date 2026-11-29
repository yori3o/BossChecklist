package com.yori3o.boss_checklist.common.event;


import com.yori3o.boss_checklist.common.config.DynamicConfigHandler;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;



/**
 * These methods are called from platform events.
 * They also check configuration settings and separate client and server logic.
 */
public class EventHandler {


    // Platform callbacks run on the game thread; do not move live entities or shared maps to the common pool.
    public static void whenEntityDeath(LivingEntity entity, DamageSource source) {
        ServerEvents.whenEntityKilled(entity, source);
    }

    public static void whenEntityAllowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (amount > 0 && !entity.isDeadOrDying()) {
            // Participation is needed even with statistics disabled.
            ServerEvents.whenEntityDamaged(entity, source, amount);
        }
    }

    public static void whenPlayerJoinToServer(ServerPlayer player) {
        ServerEvents.sendDefeatedBossesToNewPlayer(player);
    }

    public static void whenServerStarted(MinecraftServer minecraftServer) {
        ServerEvents.loadServerData(minecraftServer);
    }

    public static void whenJoinClient() {
        ClientEvents.updateClientBossDefeatedData();
    }

    public static void whenDisconnectClient() {
        ClientEvents.clearClientCache();
    }

    public static void whenClientTickStart() {
        ClientEvents.checkKeybindPressed();
    }

    public static void whenRegisterPayloads() {
        ServerEvents.registerPayloads();
    }

}