package net.neoforged.neoforge.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.common.extensions.TooltipFlagExtension;

/** A tooltip flag that also carries the live Shift/Ctrl/Alt state (client only). */
public record ClientTooltipFlag(boolean isAdvanced, boolean isCreative, boolean hasShiftDown, boolean hasControlDown, boolean hasAltDown)
        implements TooltipFlag, TooltipFlagExtension {
    /** Copies {@code flag}'s advanced/creative bits and reads the modifier keys now. */
    public static TooltipFlag of(TooltipFlag flag) {
        return new ClientTooltipFlag(flag.isAdvanced(), flag.isCreative(), Screen.hasShiftDown(), Screen.hasControlDown(), Screen.hasAltDown());
    }
}
