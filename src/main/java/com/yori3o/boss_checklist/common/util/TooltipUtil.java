package com.yori3o.boss_checklist.common.util;


import java.util.ArrayList;
import java.util.List;

//? if >=26.3 || >=26.1 <26.3 {
import org.joml.Vector2i;

//? } elif <26.1 {
//?}
import net.minecraft.client.Minecraft;
//? if >=26.3 || >=26.1 <26.3 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
//? } elif <26.1 {
//import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.network.chat.Component;


/**
 * Tooltip rendering utility.
 */
public final class TooltipUtil {


    // main method
//? if >=26.3 {
    private static final void renderTooltipMain(GuiGraphicsExtractor guiGraphics, List<ClientTooltipComponent> list, int mouseX, int mouseY) {
        guiGraphics.tooltip(
            Minecraft.getInstance().font,
            list,
            mouseX, mouseY, (screenWidth, screenHeight, x, y, tooltipWidth, tooltipHeight) -> new Vector2i(x + 12, y - 4), null, false
        );
//? } elif >=26.1 <26.3 {
//    private static final void renderTooltipMain(GuiGraphicsExtractor guiGraphics, List<ClientTooltipComponent> list, int mouseX, int mouseY) {
//        guiGraphics.tooltip(
//            Minecraft.getInstance().font,
//            list,
//            mouseX, mouseY, (screenWidth, screenHeight, x, y, tooltipWidth, tooltipHeight) -> new Vector2i(x + 12, y - 4), null
//        );
//? } elif <26.1 {
//    private static void renderTooltipMain(GuiGraphics guiGraphics, List<Component> list, int mouseX, int mouseY) {
//        guiGraphics.renderComponentTooltip(Minecraft.getInstance().font, list, mouseX, mouseY);
//?}
    }

    /**
     * supports String and any Component
     */
//? if >=26.3 || >=26.1 <26.3 {
    @SuppressWarnings("unchecked")
    public static void renderTooltip(GuiGraphicsExtractor guiGraphics, List<? extends Object> list, int mouseX, int mouseY) {
//? } elif <26.1 {
//    public static void renderTooltip(GuiGraphics guiGraphics, List<? extends Object> list, int mouseX, int mouseY) {
//?}
        if (list.isEmpty()) return;
//? if >=26.3 || >=26.1 <26.3 {
        if (list.get(0) instanceof ClientTooltipComponent) {
            renderTooltipMain(guiGraphics, (List<ClientTooltipComponent>)list, mouseX, mouseY);
        } else if (list.get(0) instanceof String) {
            List<ClientTooltipComponent> componentList = new ArrayList<>();
            for (String string : (List<String>)list) {
                componentList.add(ClientTooltipComponent.create(Component.literal(string).getVisualOrderText()));
//? } elif <26.1 {
//
//        List<Component> components = new ArrayList<>(list.size());
//        for (Object entry : list) {
//            if (entry instanceof String string) {
//                components.add(Component.literal(string));
//            } else if (entry instanceof Component component) {
//                components.add(component);
//            } else {
//                throw new IllegalArgumentException("Unsupported tooltip element: " + entry.getClass().getName());
//?}
            }
//? if >=26.3 || >=26.1 <26.3 {
            renderTooltipMain(guiGraphics, componentList, mouseX, mouseY);
        } else if (list.get(0) instanceof Component) {
            List<ClientTooltipComponent> componentList = new ArrayList<>();
            for (Component component : (List<Component>)list) {
                componentList.add(ClientTooltipComponent.create(component.getVisualOrderText()));
            }
            renderTooltipMain(guiGraphics, componentList, mouseX, mouseY);
//? } elif <26.1 {
//?}
        }
//? if >=26.3 || >=26.1 <26.3 {
//? } elif <26.1 {
//        renderTooltipMain(guiGraphics, components, mouseX, mouseY);
//?}
    }

//? if >=26.3 || >=26.1 <26.3 {
    public static void renderTooltip(GuiGraphicsExtractor guiGraphics, ClientTooltipComponent tooltip, int mouseX, int mouseY) {
        if (tooltip == null) return;
//? } elif <26.1 {
//    public static void renderTooltip(GuiGraphics guiGraphics, Component tooltip, int mouseX, int mouseY) {
//        if (tooltip == null || tooltip.getString().isEmpty()) return;
//?}
        renderTooltipMain(guiGraphics, List.of(tooltip), mouseX, mouseY);
    }

//? if >=26.3 || >=26.1 <26.3 {
    public static void renderTooltip(GuiGraphicsExtractor guiGraphics, Component tooltip, int mouseX, int mouseY) {
        if (tooltip == null || tooltip.getString().isEmpty()) return;
        renderTooltipMain(guiGraphics, List.of(ClientTooltipComponent.create(tooltip.getVisualOrderText())), mouseX, mouseY);
    }
//? } elif <26.1 {
//?}

//? if >=26.3 || >=26.1 <26.3 {

    public static void renderTooltip(GuiGraphicsExtractor guiGraphics, String tooltip, int mouseX, int mouseY) {
//? } elif <26.1 {
//    public static void renderTooltip(GuiGraphics guiGraphics, String tooltip, int mouseX, int mouseY) {
//?}
        if (tooltip == null || tooltip.isEmpty()) return;
//? if >=26.3 || >=26.1 <26.3 {
        renderTooltipMain(guiGraphics, List.of(ClientTooltipComponent.create(Component.literal(tooltip).getVisualOrderText())), mouseX, mouseY);
//? } elif <26.1 {
//        renderTooltipMain(guiGraphics, List.of(Component.literal(tooltip)), mouseX, mouseY);
//?}
    }


}