package com.yori3o.boss_checklist.common.client.gui.widget;

import com.yori3o.boss_checklist.common.client.gui.GuiTexture;

 
import net.minecraft.client.Minecraft;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? } elif <26.1 {
//import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.Button;
//? if >=26.1 {
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
//? } elif <26.1 {
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;



public class CustomButton extends Button {

    
    private final Identifier normalTex;
    private final Identifier hoverTex;
    private final Identifier pressedTex;
    private final Identifier overlayTex;

    private final int overlayWidth;
    private final int overlayHeight;

    private Identifier tex;
    private boolean pressedFlag = false;
    

    public CustomButton(
            int x, int y, int width, int height, int overlayWidth, int overlayHeight,
            Component label,
            Identifier normalTex,
            Identifier hoverTex,
            Identifier pressedTex,
            Identifier overlayTex,
            Runnable onPressAction
    ) {
        super(x, y, width, height, label, b -> onPressAction.run(), Button.DEFAULT_NARRATION);
        this.normalTex = normalTex;
        this.hoverTex = hoverTex;
        this.pressedTex = pressedTex;
        this.overlayTex = overlayTex;
        this.overlayWidth = overlayWidth;
        this.overlayHeight = overlayHeight;
    }

    @Override
//? if >=26.1 {
//? if >=26.4 {
    /*public void extractContents(GuiGraphicsExtractor guiGraphics) {
        int mouseX = guiGraphics.mouseX();
        int mouseY = guiGraphics.mouseY();
        float partialTick = guiGraphics.partialTicks();
    *///? } else {
    public void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
    //? }
//? } elif <26.1 {
//    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
//?}

        if (pressedFlag) {
            tex = pressedTex;
        } else if (this.isHoveredOrFocused()) {
            tex = hoverTex;
        } else {
            tex = normalTex;
        }


        GuiTexture.blit(guiGraphics, tex, this.getX(), this.getY(), 0, 0, this.width, this.height, this.width, this.height);
        
        if (overlayTex != null)
            GuiTexture.blit(guiGraphics, overlayTex,
                this.getX() - (int) (0.5 * (overlayWidth - width)), 
                this.getY() - (int) (0.5 * (overlayHeight - height)), 
                0, 0, 
                overlayWidth, overlayHeight, overlayWidth, overlayHeight
            );

        Component text = this.getMessage();
        if (text != null) {
            int textWidth = Minecraft.getInstance().font.width(text);
            int textX = this.getX() + (this.width - textWidth) / 2;
            int textY = this.getY() + (this.height - 8) / 2;

//? if >=26.1 {
            guiGraphics.text(Minecraft.getInstance().font, text, textX, textY, 0xFFFFFFFF, false);
//? } elif <26.1 {
//            guiGraphics.drawString(Minecraft.getInstance().font, text, textX, textY, 0xFFFFFFFF, false);
//?}
        }
    }

    @Override
//? if >=26.1 {
    public void onPress(InputWithModifiers inputWithModifiers) {
        super.onPress(inputWithModifiers); 
//? } elif <26.1 {
//    public void onPress() {
//        super.onPress(); 
//?}
    }

    @Override
//? if >=26.1 {
    public void onClick(MouseButtonEvent mouseButtonEvent, boolean bool) {
//? } elif <26.1 {
//    public void onClick(double mouseX, double mouseY) {
//?}
        pressedFlag = true;
//? if >=26.1 {
        this.onPress(null);
//? } elif <26.1 {
//        this.onPress();
//?}
    }

    @Override
//? if >=26.1 {
    public void onRelease(MouseButtonEvent mouseButtonEvent) {
//? } elif <26.1 {
//    public void onRelease(double mouseX, double mouseY) {
//?}
        pressedFlag = false;
        this.setFocused(false);
    }

}
