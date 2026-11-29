package com.yori3o.boss_checklist.common.client.gui;

//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
//? } else {
//import com.mojang.blaze3d.systems.RenderSystem;
//import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.resources.Identifier;

public final class GuiTexture {
    private GuiTexture() {
    }

//? if >=26.1 {
    static void blitStatisticsPanel(GuiGraphicsExtractor graphics, int x, int y) {
//? } else {
//    static void blitStatisticsPanel(GuiGraphics graphics, int x, int y) {
//?}
        // The first 17 rows are a placeholder for the separate statistics button.
        blit(graphics, GuiConstants.STATS_INFO_BACK, x, y + GuiConstants.STATS_TAB_WIDTH,
            0, GuiConstants.STATS_TAB_WIDTH, GuiConstants.STATS_TAB_WIDTH,
            GuiConstants.STATS_TAB_HEIGHT - GuiConstants.STATS_TAB_WIDTH,
            GuiConstants.STATS_TAB_WIDTH, GuiConstants.STATS_TAB_HEIGHT);
    }

//? if >=26.1 {
    public static void blit(GuiGraphicsExtractor graphics, Identifier texture, int x, int y,
                           float u, float v, int width, int height, int textureWidth, int textureHeight) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight);
//? } else {
//    public static void blit(GuiGraphics graphics, Identifier texture, int x, int y,
//                           float u, float v, int width, int height, int textureWidth, int textureHeight) {
//        RenderSystem.enableBlend();
//        RenderSystem.defaultBlendFunc();
//        try {
//            graphics.blit(texture, x, y, u, v, width, height, textureWidth, textureHeight);
//        } finally {
//            RenderSystem.disableBlend();
//        }
//?}
    }
}
