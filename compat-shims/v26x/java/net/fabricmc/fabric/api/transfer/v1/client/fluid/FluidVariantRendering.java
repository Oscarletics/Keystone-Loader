package net.fabricmc.fabric.api.transfer.v1.client.fluid;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * Client-side fluid display: tooltips and tint. Keystone: water is tinted with the biome water color when a world
 * position is given and the default water color otherwise; other fluids are untinted unless a handler says so.
 * Sprites are not part of this class here (Keystone does not provide getSprites yet).
 */
public final class FluidVariantRendering {
    private FluidVariantRendering() {}
    private static final Map<Fluid, FluidVariantRenderHandler> HANDLERS = new IdentityHashMap<>();
    private static final FluidVariantRenderHandler DEFAULT = new FluidVariantRenderHandler() {};

    static {
        register(Fluids.WATER, new FluidVariantRenderHandler() {
            @Override public int getColor(FluidVariant v, BlockAndTintGetter view, BlockPos pos) {
                return view != null && pos != null ? 0xFF000000 | net.minecraft.client.renderer.BiomeColors.getAverageWaterColor(view, pos) : 0xFF3F76E4;
            }
        });
    }

    public static synchronized void register(Fluid fluid, FluidVariantRenderHandler handler) { HANDLERS.put(fluid, handler); }
    public static synchronized FluidVariantRenderHandler getHandler(Fluid fluid) { return HANDLERS.get(fluid); }
    public static FluidVariantRenderHandler getHandlerOrDefault(Fluid fluid) { FluidVariantRenderHandler h = getHandler(fluid); return h == null ? DEFAULT : h; }

    public static List<Component> getTooltip(FluidVariant v) { return getTooltip(v, Minecraft.getInstance().options.advancedItemTooltips ? TooltipFlag.ADVANCED : TooltipFlag.NORMAL); }
    public static List<Component> getTooltip(FluidVariant v, boolean advanced) { return getTooltip(v, advanced ? TooltipFlag.ADVANCED : TooltipFlag.NORMAL); }
    public static List<Component> getTooltip(FluidVariant v, TooltipFlag flag) { return getTooltip(v, flag.isAdvanced(), flag); }
    public static List<Component> getTooltip(FluidVariant v, boolean advanced, TooltipFlag flag) {
        List<Component> r = new ArrayList<>();
        r.add(FluidVariantAttributes.getName(v));
        getHandlerOrDefault(v.getFluid()).appendTooltip(v, r, flag);
        if (advanced) r.add(Component.literal(BuiltInRegistries.FLUID.getKey(v.getFluid()).toString()).withStyle(ChatFormatting.DARK_GRAY));
        return r;
    }
    public static int getColor(FluidVariant v) { return getColor(v, null, null); }
    public static int getColor(FluidVariant v, BlockAndTintGetter view, BlockPos pos) { return getHandlerOrDefault(v.getFluid()).getColor(v, view, pos); }
}
