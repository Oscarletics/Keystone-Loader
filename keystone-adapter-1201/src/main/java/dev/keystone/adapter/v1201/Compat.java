package dev.keystone.adapter.v1201;

import net.minecraft.client.Minecraft;
import net.minecraft.world.food.FoodProperties;

/** Small version-specific helpers for 1.20.1. */
final class Compat {
    private Compat() {}

    /** Keystone gives absolute saturation; vanilla's builder takes a modifier (saturation = nutrition * modifier * 2). */
    static FoodProperties food(int nutrition, float saturation, boolean always) {
        FoodProperties.Builder b = new FoodProperties.Builder().nutrition(nutrition).saturationMod(nutrition == 0 ? 0f : saturation / (2f * nutrition));
        if (always) b.alwaysEat();
        return b.build();
    }

    static void screenshot(Minecraft mc) {
        net.minecraft.client.Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), c -> mc.execute(() -> mc.gui.getChat().addMessage(c)));
    }
}
