package com.yori3o.boss_checklist.common.mixin;


import com.yori3o.boss_checklist.common.client.gui.BossChecklistScreen;
import com.yori3o.boss_checklist.common.client.gui.GuiConstants;
import com.yori3o.boss_checklist.common.client.gui.widget.CustomButton;
import com.yori3o.boss_checklist.common.config.DynamicConfigHandler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


//? if >=26.4 {
/*@Mixin(net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen.class)
*///? } else {
@Mixin(InventoryScreen.class)
//? }
public abstract class InventoryScreenMixin extends Screen {


    protected InventoryScreenMixin() {
        super(Component.literal("Inventory screen"));
    }

    @Inject(
        method = "init()V", 
        at = @At(value = "TAIL")
    )
    private void BossChecklist$addBossChecklistButton(CallbackInfo ci) {
        // 26.4 moved init to the recipe book base class, shared with crafting and furnaces.
        if (!((Object) this instanceof InventoryScreen)) return;
        if (DynamicConfigHandler.client().inventoryOpenButtonEnabled) {
            int x;
            int y;
            if (DynamicConfigHandler.client().alignInventoryButtonToCenter) {
                x = this.width / 2 + DynamicConfigHandler.client().inventoryOpenButtonXOffset;
                y = this.height / 2 + DynamicConfigHandler.client().inventoryOpenButtonYOffset;
            } else {
                x = DynamicConfigHandler.client().inventoryOpenButtonXOffset;
                y = DynamicConfigHandler.client().inventoryOpenButtonYOffset;
            }

            CustomButton openButton = new CustomButton(
                x, 
                y, 
                20, 
                20, 
                0, 
                0, 
                Component.empty(), 
                GuiConstants.OPEN_BUTTON_TEXTURE, 
                GuiConstants.OPEN_BUTTON_TEXTURE_hovered, 
                GuiConstants.OPEN_BUTTON_TEXTURE_hovered, 
                null, 
                () -> {
//? if >=26.2 {
                    Minecraft.getInstance().gui.setScreen(new BossChecklistScreen(this));
//? } elif <26.2 {
//                    Minecraft.getInstance().setScreen(new BossChecklistScreen(this));
//?}
                }
            );

            this.addRenderableWidget(openButton);
        }
    }
}

