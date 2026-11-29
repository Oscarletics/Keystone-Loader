package net.neoforged.neoforge.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.TooltipFlag;

/** A tooltip flag that also carries the live Shift/Ctrl/Alt state (client only). */
public record ClientTooltipFlag(boolean isAdvanced, boolean isCreative, boolean hasShiftDown, boolean hasControlDown, boolean hasAltDown) implements TooltipFlag {
    /** Copies {@code flag}'s advanced/creative bits and reads the modifier keys now. */
    public static TooltipFlag of(TooltipFlag flag) {
        Minecraft mc = Minecraft.getInstance();
        return new ClientTooltipFlag(flag.isAdvanced(), flag.isCreative(), mc.hasShiftDown(), mc.hasControlDown(), mc.hasAltDown());
    }
}
