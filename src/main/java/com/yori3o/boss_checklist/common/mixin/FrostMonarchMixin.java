package com.yori3o.boss_checklist.common.mixin;

import com.yori3o.boss_checklist.common.event.EventHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "lne.entity.frozen_depths.mob.frostmonarch.FrostMonarchEntity", remap = false)
abstract class FrostMonarchMixin {
    // The monarch runs its own death sequence and skips the vanilla living death hooks.
    @Inject(method = "dropLootManually", at = @At("RETURN"), require = 0, remap = false)
    private void bossChecklist$recordFrostMonarchDeath(ServerLevel level, DamageSource source, CallbackInfo ci) {
        EventHandler.whenEntityDeath((LivingEntity) (Object) this, source);
    }
}
