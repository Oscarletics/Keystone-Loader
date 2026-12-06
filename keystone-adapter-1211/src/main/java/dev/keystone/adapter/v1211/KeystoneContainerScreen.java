package dev.keystone.adapter.v1211;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Texture-less container screen drawn with fill rectangles. */
public final class KeystoneContainerScreen extends AbstractContainerScreen<KeystoneContainerMenu> {
    public KeystoneContainerScreen(KeystoneContainerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = KeystoneContainerMenu.imageWidth();
        this.imageHeight = KeystoneContainerMenu.imageHeight(menu.def);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        g.fill(x, y, x + w, y + h, 0xE0101018);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xE03A3A42);
        for (Slot slot : menu.slots) {
            int sx = leftPos + slot.x, sy = topPos + slot.y;
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0xFF1A1A1A);
            g.fill(sx, sy, sx + 16, sy + 16, 0xFF8B8B8B);
        }
    }
}
