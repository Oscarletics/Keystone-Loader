package dev.keystone.compat.mixin.neo;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** NeoForge 26.x public getters on AbstractContainerScreen (JEI and other GUI handlers call these). */
@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenAccessMixin {
    @Shadow protected int leftPos, topPos, imageWidth, imageHeight;
    @Shadow protected Slot hoveredSlot;

    public int getLeftPos() { return leftPos; }
    public int getTopPos() { return topPos; }
    public int getImageWidth() { return imageWidth; }
    public int getImageHeight() { return imageHeight; }
    public int getXSize() { return imageWidth; }
    public int getYSize() { return imageHeight; }
    public Slot getSlotUnderMouse() { return hoveredSlot; }
    public Slot getHoveredSlot() { return hoveredSlot; }
}
