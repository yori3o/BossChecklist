package com.yori3o.boss_checklist.common.util;


//? if >=26.3 {
//? } elif <26.3 {
//import org.lwjgl.glfw.GLFW;
//
//?}
import net.minecraft.client.Minecraft;
//? if >=26.3 {

import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.system.MemoryStack;
//? } elif <26.3 {
//?}


public final class MoveCursorUtil {

    public static void setCursorPos(int newX, int newY, long window) {
//? if >=26.3 {
        try {
            SDLMouse.SDL_WarpMouseInWindow(window, newX, newY);
        } catch (RuntimeException e) {
            LoggerUtil.errorWithException("Failed to warp mouse cursor to " + newX + ", " + newY + ": ", e);
        }
//? } elif <26.3 {
//        GLFW.glfwSetCursorPos(window, newX, newY);
//?}
    }

    public static void moveCursor(int deltaX, int deltaY, long window) {
//? if >=26.3 {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var x = stack.mallocFloat(1);
            var y = stack.mallocFloat(1);
//? } elif <26.3 {
//        double[] x = new double[1];
//        double[] y = new double[1];
//?}

//? if >=26.3 {
            SDLMouse.SDL_GetMouseState(x, y);
//? } elif <26.3 {
//        GLFW.glfwGetCursorPos(window, x, y);
//?}

//? if >=26.3 {
            float mouseX = x.get(0);
            float mouseY = y.get(0);
            SDLMouse.SDL_WarpMouseInWindow(window, mouseX + deltaX, mouseY + deltaY);
        } catch (RuntimeException e) {
            LoggerUtil.errorWithException(
                "Failed to move mouse cursor by " + deltaX + ", " + deltaY + ": ",
                e
            );
        }
//? } elif <26.3 {
//        double mouseX = x[0];
//        double mouseY = y[0];
//        GLFW.glfwSetCursorPos(window, mouseX + deltaX, mouseY + deltaY);
//?}
    }

    public static void moveCursorInChecklist(long window, int rowDelta, int pageDelta) {
        final int ROW_SPACING = Minecraft.getInstance().options.guiScale().get() * 18;
        final int PAGE_SPACING = Minecraft.getInstance().options.guiScale().get() * 132;

        moveCursor(pageDelta * PAGE_SPACING, rowDelta * ROW_SPACING, window);
    }
}