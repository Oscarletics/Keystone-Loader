package net.minecraftforge.client.gui.overlay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
/** Forge's HUD class. Keystone keeps the vanilla Gui, so code that casts Minecraft.gui to ForgeGui fails (and its overlay is turned off). */
public class ForgeGui extends Gui {
    public int leftHeight = 39, rightHeight = 39;
    public ForgeGui(Minecraft mc) { super(mc, mc.getItemRenderer()); }
    public boolean shouldDrawSurvivalElements() { Minecraft mc = Minecraft.getInstance(); return mc.gameMode != null && mc.gameMode.canHurtPlayer() && mc.getCameraEntity() instanceof net.minecraft.world.entity.player.Player; }
    public Minecraft getMinecraft() { return Minecraft.getInstance(); }
    public void setupOverlayRenderState(boolean blend, boolean depth) {}
}
