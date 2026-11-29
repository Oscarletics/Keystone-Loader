package dev.keystone.compat.neoforge;

import java.lang.reflect.Method;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * Fluid → FluidType on 26.x (NeoForge patches {@code getFluidType()} into Fluid and FluidState; converted mods call
 * these instead). Vanilla fluids get Keystone's empty/water/lava types; modded fluids report their own.
 */
public final class FluidTypes {
    private FluidTypes() {}
    private static final FluidType EMPTY = new FluidType(FluidType.Properties.create().descriptionId("block.minecraft.air")
        .motionScale(1).canPushEntity(false).canSwim(false).canDrown(false).fallDistanceModifier(1).pathType(null).adjacentPathType(null).density(0).temperature(0).viscosity(0));
    private static final FluidType WATER = new FluidType(FluidType.Properties.create().descriptionId("block.minecraft.water")
        .fallDistanceModifier(0).canExtinguish(true).canConvertToSource(true).supportsBoating(true).canHydrate(true).isWaterLike(true).canDrown(true)
        .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL).sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH));
    private static final FluidType LAVA = new FluidType(FluidType.Properties.create().descriptionId("block.minecraft.lava")
        .canSwim(false).canDrown(false).pathType(PathType.LAVA).adjacentPathType(null).lightLevel(15).density(3000).viscosity(6000).temperature(1300)
        .rarity(Rarity.COMMON).sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA).sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA));

    public static FluidType empty() { return EMPTY; }
    public static FluidType water() { return WATER; }
    public static FluidType lava() { return LAVA; }
    public static boolean isVanilla(FluidType t) { return t == EMPTY || t == WATER || t == LAVA; }

    private static final ClassValue<Method> OWN = new ClassValue<>() {
        @Override protected Method computeValue(Class<?> c) {
            try { Method m = c.getMethod("getFluidType"); return FluidType.class.isAssignableFrom(m.getReturnType()) ? m : null; }
            catch (NoSuchMethodException e) { return null; }
        }
    };

    /** {@code fluid.getFluidType()} */
    public static FluidType of(Fluid f) {
        if (f instanceof BaseFlowingFluid b) return b.getFluidType();
        if (f == Fluids.EMPTY) return EMPTY;
        if (f == Fluids.WATER || f == Fluids.FLOWING_WATER) return WATER;
        if (f == Fluids.LAVA || f == Fluids.FLOWING_LAVA) return LAVA;
        Method m = OWN.get(f.getClass());
        if (m != null) {
            try { return (FluidType) m.invoke(f); }
            catch (ReflectiveOperationException e) { throw new IllegalStateException("getFluidType() of " + f, e); }
        }
        return EMPTY;
    }

    /** {@code fluidState.getFluidType()} */
    public static FluidType ofState(FluidState s) { return of(s.getType()); }
}
