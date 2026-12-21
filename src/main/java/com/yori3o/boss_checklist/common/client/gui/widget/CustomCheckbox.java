package com.yori3o.boss_checklist.common.client.gui.widget;

import com.yori3o.boss_checklist.common.client.gui.GuiTexture;

import com.yori3o.boss_checklist.common.client.boss.BossEntry;
import com.yori3o.boss_checklist.common.client.data.BossRegistry;
import com.yori3o.boss_checklist.common.client.gui.BossChecklistScreen;
import com.yori3o.boss_checklist.common.client.gui.GuiConstants;
import com.yori3o.boss_checklist.common.config.DynamicConfigHandler;
import com.yori3o.boss_checklist.common.sound.SoundRegistry;
import com.yori3o.boss_checklist.common.util.TooltipUtil;
import com.mojang.blaze3d.platform.InputConstants;
 
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? } elif <26.1 {
//import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=26.1 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//? } elif <26.1 {
//?}
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.function.Consumer;



public class CustomCheckbox extends AbstractWidget {

    
    private boolean selected;
    private boolean isLabelClickDoingAnything;
    private final Consumer<Boolean> onValueChange;
    private Runnable onLabelClick;

    private static final float SCALE = 0.5f;
    private static final float TEXT_SCALE = 1.0f; 
    private static final int LOGICAL_BOX = 16;    
    private static final int PADDING = 4;         // between box and text

    private final int MAX_LENGTH;

    private boolean renderNotice = false;

    private int labelLen;
    private int labelHeight;

    public boolean avoidFocusedLogic = false;
    public boolean isAnimating = false;
    public boolean animationPlayed = true;
    public long animationStartTime = 0L;
    private static final int ANIMATION_DURATION_MS = 105;
    private static final int FRAME_COUNT = 6;

    public Component tooltip;


    public CustomCheckbox(int x, int y, Component label, int maxLength, boolean selected, Consumer<Boolean> onValueChange) {
        super(x, y,
            (int) (LOGICAL_BOX * SCALE + Minecraft.getInstance().font.width(label) * TEXT_SCALE + PADDING * 2),
            (int) (LOGICAL_BOX * SCALE),
            label
        );

        this.selected = selected;
        this.onValueChange = onValueChange;
        MAX_LENGTH = maxLength;

        Font font = Minecraft.getInstance().font;
        labelLen = (int) (font.width(this.getMessage()) * TEXT_SCALE);
        labelHeight = (int) (font.split(label, MAX_LENGTH).size() * font.lineHeight);
    }

    public void setRenderNotice(boolean renderNotice) {
        this.renderNotice = renderNotice;
    }

    public void setOnLabelClick(Runnable onLabelClick) {
        this.onLabelClick = onLabelClick;
        isLabelClickDoingAnything = onLabelClick != null;
    }

    public void setTooltipOnBox(Component tooltip) {
        this.tooltip = tooltip;
    }

    @Override
//? if >=26.1 {
//? if >=26.4 {
    /*public void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics) {
        int mouseX = guiGraphics.mouseX();
        int mouseY = guiGraphics.mouseY();
        float partialTick = guiGraphics.partialTicks();
    *///? } else {
    public void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
    //? }
//? } elif <26.1 {
//    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
//?}
        int sx = this.getX();
        int sy = this.getY();
        int boxScreen = (int) (LOGICAL_BOX * SCALE);

        boolean hoverBoxMouse = (mouseX >= sx && mouseY >= sy && mouseX < sx + boxScreen && mouseY < sy + boxScreen);
        
        boolean hoverBoxFocused = !avoidFocusedLogic && this.isFocused() && onLabelClick == null;

        boolean hoverBox = hoverBoxFocused || hoverBoxMouse;

        int labelStart = sx + boxScreen + PADDING;
        
        boolean hoverLabel = (!avoidFocusedLogic && this.isFocused()) 
                || (mouseX >= labelStart && mouseY >= sy && mouseX < labelStart + labelLen && mouseY < sy + labelHeight);

//? if >=26.1 {
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(sx, sy);
        guiGraphics.pose().scale(SCALE);
//? } elif <26.1 {
//        guiGraphics.pose().pushPose();
//        guiGraphics.pose().translate(sx, sy, 0);
//        guiGraphics.pose().scale(SCALE, SCALE, 1);
//?}

        if (renderNotice) {
            GuiTexture.blit(guiGraphics, GuiConstants.NOTICE, -19, -19, 0, 0, 54, 54, 54, 54);
        }
        GuiTexture.blit(guiGraphics, GuiConstants.CHECKBOX, 0, 0, 0, 0, LOGICAL_BOX, LOGICAL_BOX, LOGICAL_BOX, LOGICAL_BOX);

        if (hoverBox) {
            guiGraphics.fill(0, 0, LOGICAL_BOX, LOGICAL_BOX, 0x54FFFFFF);
        }

        if (this.selected) {
            if (DynamicConfigHandler.client().animationsEnabled) {
                int frameIndex = FRAME_COUNT - 1; // last frame by default

                if (isAnimating && !animationPlayed) {
                    long elapsed = System.currentTimeMillis() - animationStartTime;
                    float progress = (float) elapsed / ANIMATION_DURATION_MS;

                    if (progress >= 1.0f) {
                        progress = 1.0f;
                        isAnimating = false;
                        animationPlayed = true;
                    }

                    frameIndex = Math.min((int) (progress * FRAME_COUNT), FRAME_COUNT - 1);
                }

                Identifier frameTexture = Identifier.fromNamespaceAndPath(
                    "boss_checklist",
                    "textures/gui/checkmark/checkmark_" + frameIndex + ".png"
                );
                GuiTexture.blit(guiGraphics, frameTexture, -2, -2, 0, 0, 20, 20, 20, 20);
            } else {
                GuiTexture.blit(guiGraphics,
                    Identifier.fromNamespaceAndPath("boss_checklist", "textures/gui/checkmark/checkmark_5.png"),
                    -2, -2, 0, 0, 20, 20, 20, 20
                );
            }
        }


//? if >=26.1 {
        guiGraphics.pose().popMatrix();
//? } elif <26.1 {
//        guiGraphics.pose().popPose();
//?}

//? if >=26.1 {
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(labelStart, sy);
        guiGraphics.pose().scale(TEXT_SCALE, TEXT_SCALE);
//? } elif <26.1 {
//        guiGraphics.pose().pushPose();
//        guiGraphics.pose().translate(labelStart, sy, 0);
//        guiGraphics.pose().scale(TEXT_SCALE, TEXT_SCALE, 1);
//?}

        int textColor;
        if (isLabelClickDoingAnything) {
            if (hoverLabel) {
                textColor = this.selected ? 0xFF4DBD4D : 0xFFD69494;
            } else {
                textColor = this.selected ? 0xFF209920 : 0xFFAA5555;
            }
        } else {
            textColor = 0xFF323538;
        }

//? if >=26.1 {
        guiGraphics.textWithWordWrap(Minecraft.getInstance().font, this.getMessage(), 0, 0, MAX_LENGTH, textColor, false);
//? } elif <26.1 {
//        guiGraphics.drawWordWrap(Minecraft.getInstance().font, this.getMessage(), 0, 0, MAX_LENGTH, textColor);
//?}

//? if >=26.1 {
        guiGraphics.pose().popMatrix();
//? } elif <26.1 {
//        guiGraphics.pose().popPose();
//?}

        if (hoverBoxMouse) {
            TooltipUtil.renderTooltip(guiGraphics, tooltip, mouseX, mouseY);
        } else if (hoverBoxFocused) {
            TooltipUtil.renderTooltip(guiGraphics, tooltip, (int)(this.getX() + LOGICAL_BOX * SCALE * 0.5), (int)(this.getY() + LOGICAL_BOX * SCALE * 0.5));
        }
    }

    @Override
//? if >=26.1 {
    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        int button = mouseButtonEvent.button();
        int mouseX = (int) mouseButtonEvent.x();
        int mouseY = (int) mouseButtonEvent.y();
//? } elif <26.1 {
//    public boolean mouseClicked(double mouseX, double mouseY, int button) {
//?}
        if (!this.active || !this.visible || button != InputConstants.MOUSE_BUTTON_LEFT) return false;

        int sx = this.getX();
        int sy = this.getY();
        int boxScreen = (int) (LOGICAL_BOX * SCALE);

        if (mouseX >= sx && mouseY >= sy && mouseX < sx + boxScreen && mouseY < sy + boxScreen) {
            invertValue();
            avoidFocusedLogic = true;
            return true;
        }

        int labelStart = sx + boxScreen + PADDING;
        int labelLen = (int) (Minecraft.getInstance().font.width(this.getMessage()) * TEXT_SCALE);
        if (mouseX >= labelStart && mouseY >= sy && mouseX < labelStart + labelLen && mouseY < sy + boxScreen) {
            if (this.onLabelClick != null) {
//? if >=26.1 {
                onClick(null, true);
//? } elif <26.1 {
//                onClick(0, 0);
//?}
                avoidFocusedLogic = true;
                return true;
            }
        }

        return false;
    }

    @Override
//? if >=26.1 {
    public void onClick(MouseButtonEvent mouseButtonEvent, boolean bool) {
//? } elif <26.1 {
//    public void onClick(double mouseX, double mouseY) {
//?}
        renderNotice = false;
        this.onLabelClick.run();
    }

    public void invertValue() {
        this.selected = !this.selected;
        if (this.onValueChange != null) this.onValueChange.accept(this.selected);

        renderNotice = false;

        if (this.selected) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundRegistry.CHECKMARK_ADDED, 1.0F));
            if (DynamicConfigHandler.client().animationsEnabled) {
                this.isAnimating = true;
                this.animationPlayed = false;
                this.animationStartTime = System.currentTimeMillis();
            }
        } else {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundRegistry.CHECKMARK_DELETED, 1.0F));
            if (DynamicConfigHandler.client().animationsEnabled) {
                this.isAnimating = false;
                this.animationPlayed = true;
            }
        }
    }

    public int getLabelHeight() {
        return labelHeight;
    }

    @Override
//? if >=26.1 {
    public boolean keyPressed(KeyEvent keyEvent) {
        if (InputConstants.KEY_RETURN == keyEvent.key()) {
//? } elif <26.1 {
//    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//        if (InputConstants.KEY_RETURN == keyCode) {
//?}
            if (this.isFocused() && !avoidFocusedLogic) {
                if (this.onLabelClick != null) {
//? if >=26.1 {
                    onClick(null, true);
//? } elif <26.1 {
//                    onClick(0, 0);
//?}
                } else if (this.onValueChange != null) {
                    invertValue();
                }
            }
        }
//? if >=26.1 {
        return super.keyPressed(keyEvent);
//? } elif <26.1 {
//        return super.keyPressed(keyCode, scanCode, modifiers);
//?}
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean s) {
        this.selected = s;
    }

    @Override
//? if >=26.1 {
    public void onRelease(MouseButtonEvent mouseButtonEvent) {
//? } elif <26.1 {
//    public void onRelease(double mouseX, double mouseY) {
//?}
        avoidFocusedLogic = false;
        this.setFocused(false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }



    private BossChecklistScreen screen;
    private BossEntry boss;

    public void setBossToMoveWithMouseScroll(BossChecklistScreen screen, BossEntry boss) {
        this.screen = screen;
        this.boss = boss;
    }

    public void moveBossPosition(boolean up, boolean moveCursor, long window) {
        BossRegistry.moveBossPosition(up, boss.definition(), screen, moveCursor, window);
        screen.invalidateNames = true;
        screen.reloadNamesMap();
        screen.updatePage();
    }
}
