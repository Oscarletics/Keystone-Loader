package net.neoforged.neoforge.fluids;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.common.SoundAction;

/**
 * The physical properties of a fluid (shared by its source and flowing forms): Keystone's implementation of NeoForge's
 * FluidType, data and the common queries; rarely used behaviour hooks are generated stubs (see StubRest).
 */
@dev.keystone.compat.StubRest
public class FluidType {
    public static final int BUCKET_VOLUME = 1000;
    private String descriptionId;
    private final double motionScale;
    private final boolean canPushEntity, canSwim, canDrown, canExtinguish, canConvertToSource, supportsBoating, canHydrate, isWaterLike;
    private final float fallDistanceModifier;
    private final PathType pathType, adjacentPathType;
    private final int lightLevel, density, temperature, viscosity;
    private final Rarity rarity;
    private final DripstoneDripInfo dripInfo;
    protected final Map<SoundAction, SoundEvent> sounds;

    public FluidType(Properties p) {
        descriptionId = p.descriptionId; motionScale = p.motionScale; canPushEntity = p.canPushEntity; canSwim = p.canSwim;
        canDrown = p.canDrown; canExtinguish = p.canExtinguish; canConvertToSource = p.canConvertToSource;
        supportsBoating = p.supportsBoating; canHydrate = p.canHydrate; isWaterLike = p.isWaterLike;
        fallDistanceModifier = p.fallDistanceModifier; pathType = p.pathType; adjacentPathType = p.adjacentPathType;
        lightLevel = p.lightLevel; density = p.density; temperature = p.temperature; viscosity = p.viscosity;
        rarity = p.rarity; dripInfo = p.dripInfo; sounds = Map.copyOf(p.sounds);
    }

    public Component getDescription() { return Component.translatable(getDescriptionId()); }
    public String getDescriptionId() {
        if (descriptionId == null) {
            descriptionId = net.minecraft.util.Util.makeDescriptionId("fluid_type",
                net.neoforged.neoforge.registries.NeoForgeRegistries.FLUID_TYPES.getKey(this));
        }
        return descriptionId;
    }
    public int getLightLevel() { return lightLevel; }
    public int getDensity() { return density; }
    public int getTemperature() { return temperature; }
    public int getViscosity() { return viscosity; }
    public Rarity getRarity() { return rarity; }
    public DripstoneDripInfo getDripInfo() { return dripInfo; }
    public SoundEvent getSound(SoundAction action) { return sounds.get(action); }
    public double motionScale(Entity e) { return motionScale; }
    public boolean canPushEntity(Entity e) { return canPushEntity; }
    public boolean canSwim(Entity e) { return canSwim; }
    public float getFallDistanceModifier(Entity e) { return fallDistanceModifier; }
    public boolean canExtinguish(Entity e) { return canExtinguish; }
    public boolean canDrownIn(LivingEntity e) { return canDrown; }
    public boolean canHydrate(Entity e) { return canHydrate; }
    public SoundEvent getSound(Entity e, SoundAction action) { return getSound(action); }
    public boolean canExtinguish(FluidState s, BlockGetter g, BlockPos p) { return canExtinguish; }
    public boolean canConvertToSource(FluidState s, LevelReader r, BlockPos p) { return canConvertToSource; }
    public PathType getBlockPathType(FluidState s, BlockGetter g, BlockPos p, net.minecraft.world.entity.Mob mob, boolean canFluidLog) { return pathType; }
    public PathType getAdjacentBlockPathType(FluidState s, BlockGetter g, BlockPos p, net.minecraft.world.entity.Mob mob, PathType original) { return adjacentPathType; }
    public SoundEvent getSound(LivingEntity e, BlockGetter g, BlockPos p, SoundAction action) { return getSound(action); }
    public int getLightLevel(FluidState s, BlockAndLightGetter g, BlockPos p) { return lightLevel; }
    public int getDensity(FluidState s, BlockAndLightGetter g, BlockPos p) { return density; }
    public int getTemperature(FluidState s, BlockAndLightGetter g, BlockPos p) { return temperature; }
    public int getViscosity(FluidState s, BlockAndLightGetter g, BlockPos p) { return viscosity; }
    public boolean getIsWaterLike() { return isWaterLike; }
    public boolean canConvertToSource(FluidStack stack) { return canConvertToSource; }
    public SoundEvent getSound(FluidStack stack, SoundAction action) { return getSound(action); }
    public Component getDescription(FluidStack stack) { return Component.translatable(getDescriptionId(stack)); }
    public String getDescriptionId(FluidStack stack) { return getDescriptionId(); }
    public boolean canHydrate(FluidStack stack) { return canHydrate; }
    public int getLightLevel(FluidStack stack) { return lightLevel; }
    public int getDensity(FluidStack stack) { return density; }
    public int getTemperature(FluidStack stack) { return temperature; }
    public int getViscosity(FluidStack stack) { return viscosity; }
    public Rarity getRarity(FluidStack stack) { return rarity; }
    public final boolean isAir() { return this == dev.keystone.compat.neoforge.FluidTypes.empty(); }
    public final boolean isVanilla() { return dev.keystone.compat.neoforge.FluidTypes.isVanilla(this); }
    public ItemStack getBucket(FluidStack stack) { return new ItemStack(stack.getFluid().getBucket()); }
    public final boolean isLighterThanAir() { return density <= 0; }
    @Override public String toString() { return "FluidType[" + descriptionId + "]"; }

    public record DripstoneDripInfo(float chance, ParticleOptions dripParticle, Block filledCauldron) {}

    public static final class Properties {
        private String descriptionId;
        private double motionScale = 0.014;
        private boolean canPushEntity = true, canSwim = true, canDrown, canExtinguish, canConvertToSource, supportsBoating, canHydrate, isWaterLike;
        private float fallDistanceModifier = 0.5F;
        private PathType pathType = PathType.WATER, adjacentPathType = PathType.WATER_BORDER;
        private final Map<SoundAction, SoundEvent> sounds = new HashMap<>();
        private int lightLevel, density = 1000, temperature = 300, viscosity = 1000;
        private Rarity rarity = Rarity.COMMON;
        private DripstoneDripInfo dripInfo;
        private Properties() {}
        public static Properties create() { return new Properties(); }
        public Properties descriptionId(String v) { descriptionId = v; return this; }
        public Properties motionScale(double v) { motionScale = v; return this; }
        public Properties canPushEntity(boolean v) { canPushEntity = v; return this; }
        public Properties canSwim(boolean v) { canSwim = v; return this; }
        public Properties canDrown(boolean v) { canDrown = v; return this; }
        public Properties fallDistanceModifier(float v) { fallDistanceModifier = v; return this; }
        public Properties canExtinguish(boolean v) { canExtinguish = v; return this; }
        public Properties canConvertToSource(boolean v) { canConvertToSource = v; return this; }
        public Properties supportsBoating(boolean v) { supportsBoating = v; return this; }
        public Properties pathType(PathType v) { pathType = v; return this; }
        public Properties adjacentPathType(PathType v) { adjacentPathType = v; return this; }
        public Properties sound(SoundAction a, SoundEvent s) { sounds.put(a, s); return this; }
        public Properties canHydrate(boolean v) { canHydrate = v; return this; }
        public Properties lightLevel(int v) { lightLevel = v; return this; }
        public Properties density(int v) { density = v; return this; }
        public Properties temperature(int v) { temperature = v; return this; }
        public Properties viscosity(int v) { viscosity = v; return this; }
        public Properties rarity(Rarity v) { rarity = v; return this; }
        public Properties addDripstoneDripping(float chance, ParticleOptions particle, Block cauldron, SoundEvent sound) {
            dripInfo = new DripstoneDripInfo(chance, particle, cauldron);
            if (sound != null) sounds.put(net.neoforged.neoforge.common.SoundActions.CAULDRON_DRIP, sound);
            return this;
        }
        public Properties isWaterLike(boolean v) { isWaterLike = v; return this; }
    }
}
