package net.fabricmc.fabric.api.transfer.v1.client.fluid;

import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;

/** How a fluid variant is shown on the client: extra tooltip lines and tint color. */
public interface FluidVariantRenderHandler {
    default void appendTooltip(FluidVariant fluidVariant, List<Component> tooltip, TooltipFlag tooltipType) {}
    default int getColor(FluidVariant fluidVariant, BlockAndTintGetter view, BlockPos pos) { return -1; }
}
