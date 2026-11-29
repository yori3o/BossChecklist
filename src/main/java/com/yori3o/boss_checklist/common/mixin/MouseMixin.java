package com.yori3o.boss_checklist.common.mixin;


import java.util.Optional;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.yori3o.boss_checklist.common.client.gui.BossChecklistScreen;
import com.yori3o.boss_checklist.common.client.gui.EditorScreen;
import com.yori3o.boss_checklist.common.client.gui.widget.CustomCheckbox;
import com.yori3o.boss_checklist.common.client.gui.widget.CustomNumberEditBox;
import com.yori3o.boss_checklist.common.util.LoggerUtil;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;



@Mixin(MouseHandler.class)
public class MouseMixin
{
	@Inject(at = @At("RETURN"), method = "onScroll(JDD)V")
	private void onOnMouseScroll(long window, double horizontal,
		double vertical, CallbackInfo ci)
	{
        try {
//? if >=26.2 {
            if (Minecraft.getInstance().gui.screen() instanceof EditorScreen screen) {
//? } elif <26.2 {
//            if (Minecraft.getInstance().screen instanceof EditorScreen screen) {
//?}
                if (screen.getFocused() instanceof CustomNumberEditBox box) {
                    box.onScroll(vertical);
                }
            }
//? if >=26.2 {
            if (Minecraft.getInstance().hasAltDown()) {
                if (Minecraft.getInstance().gui.screen() instanceof BossChecklistScreen screen) {
//? } elif >=26.1 <26.2 {
//            if (Minecraft.getInstance().hasAltDown()) {
//                if (Minecraft.getInstance().screen instanceof BossChecklistScreen screen) {
//? } elif <26.1 {
//            if (net.minecraft.client.gui.screens.Screen.hasAltDown()) {
//                if (Minecraft.getInstance().screen instanceof BossChecklistScreen screen) {
//?}
                    if (vertical == 0) return;
                    Optional<GuiEventListener> o = screen.getChildAt(
                        Minecraft.getInstance().mouseHandler.xpos() * Minecraft.getInstance().getWindow().getGuiScaledWidth() / Minecraft.getInstance().getWindow().getScreenWidth(),
                        Minecraft.getInstance().mouseHandler.ypos() * Minecraft.getInstance().getWindow().getGuiScaledHeight() / Minecraft.getInstance().getWindow().getScreenHeight()
                    );
                    if (o.isPresent() && o.get() instanceof CustomCheckbox box) {
                        box.moveBossPosition(vertical > 0, true, window);
                    }
                }
            }
        } catch (RuntimeException e) {
            LoggerUtil.errorWithException("Failed to handle mouse scroll in Boss Checklist: ", e);
        }
	}
}