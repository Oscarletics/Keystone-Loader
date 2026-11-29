package net.fabricmc.fabric.api.transfer.v1.fluid;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluids;

/** Fluid attributes by fluid; water and lava have their vanilla values. */
public final class FluidVariantAttributes {
    private FluidVariantAttributes() {}
    private static final Map<Fluid, FluidVariantAttributeHandler> HANDLERS = new IdentityHashMap<>();
    private static final FluidVariantAttributeHandler DEFAULT = new FluidVariantAttributeHandler() {};
    private static volatile boolean coloredVanillaNames;

    static {
        register(Fluids.WATER, new FluidVariantAttributeHandler() {
            @Override public int getAssociatedColor(FluidVariant v) { return 0xFF3F76E4; }
            @Override public Optional<SoundEvent> getFillSound(FluidVariant v) { return Optional.of(SoundEvents.BUCKET_FILL); }
            @Override public Optional<SoundEvent> getEmptySound(FluidVariant v) { return Optional.of(SoundEvents.BUCKET_EMPTY); }
        });
        register(Fluids.LAVA, new FluidVariantAttributeHandler() {
            @Override public int getAssociatedColor(FluidVariant v) { return 0xFFFF6600; }
            @Override public Optional<SoundEvent> getFillSound(FluidVariant v) { return Optional.of(SoundEvents.BUCKET_FILL_LAVA); }
            @Override public Optional<SoundEvent> getEmptySound(FluidVariant v) { return Optional.of(SoundEvents.BUCKET_EMPTY_LAVA); }
            @Override public int getLightEmission(FluidVariant v) { return 15; }
            @Override public int getTemperature(FluidVariant v) { return FluidConstants.LAVA_TEMPERATURE; }
            @Override public int getViscosity(FluidVariant v, Level w) { return w != null && w.dimension() == Level.NETHER ? FluidConstants.LAVA_VISCOSITY_NETHER : FluidConstants.LAVA_VISCOSITY; }
        });
    }

    public static synchronized void register(Fluid fluid, FluidVariantAttributeHandler handler) {
        HANDLERS.put(fluid, handler);
        if (fluid instanceof FlowingFluid f) { HANDLERS.putIfAbsent(f.getFlowing(), handler); HANDLERS.putIfAbsent(f.getSource(), handler); }
    }
    public static synchronized FluidVariantAttributeHandler getHandler(Fluid fluid) { return HANDLERS.get(fluid); }
    public static FluidVariantAttributeHandler getHandlerOrDefault(Fluid fluid) { FluidVariantAttributeHandler h = getHandler(fluid); return h == null ? DEFAULT : h; }
    private static FluidVariantAttributeHandler h(FluidVariant v) { return getHandlerOrDefault(v.getFluid()); }
    public static Component getName(FluidVariant v) {
        return coloredVanillaNames || (v.getFluid() != Fluids.WATER && v.getFluid() != Fluids.LAVA) ? h(v).getColoredName(v) : h(v).getName(v);
    }
    public static Component getColoredName(FluidVariant v) { return h(v).getColoredName(v); }
    public static int getAssociatedColor(FluidVariant v) { return h(v).getAssociatedColor(v); }
    public static SoundEvent getFillSound(FluidVariant v) { return h(v).getFillSound(v).orElse(SoundEvents.BUCKET_FILL); }
    public static SoundEvent getEmptySound(FluidVariant v) { return h(v).getEmptySound(v).orElse(SoundEvents.BUCKET_EMPTY); }
    public static int getLuminance(FluidVariant v) { return h(v).getLightEmission(v); }
    public static int getTemperature(FluidVariant v) { return h(v).getTemperature(v); }
    public static int getViscosity(FluidVariant v, Level world) { return h(v).getViscosity(v, world); }
    public static boolean isLighterThanAir(FluidVariant v) { return h(v).isLighterThanAir(v); }
    public static void enableColoredVanillaFluidNames() { coloredVanillaNames = true; }
}
