package net.neoforged.neoforge.common;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * NeoForge's mod class: Keystone implements the fluid types, the optional milk fluid and the feature switches;
 * the other registry holders are generated stubs (see StubRest).
 */
@dev.keystone.compat.StubRest
@SuppressWarnings({"unchecked", "rawtypes"})
public class NeoForgeMod {
    public static final String MOD_ID = "neoforge";
    public static final String VERSION_CHECK_CAT = "version_checking";

    public static final Holder<FluidType> EMPTY_TYPE = Holder.direct(dev.keystone.compat.neoforge.FluidTypes.empty());
    public static final Holder<FluidType> WATER_TYPE = Holder.direct(dev.keystone.compat.neoforge.FluidTypes.water());
    public static final Holder<FluidType> LAVA_TYPE = Holder.direct(dev.keystone.compat.neoforge.FluidTypes.lava());

    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath(MOD_ID, n); }
    public static final DeferredHolder<FluidType, FluidType> MILK_TYPE = (DeferredHolder) DeferredHolder.create(NeoForgeRegistries.Keys.FLUID_TYPES, id("milk"));
    public static final DeferredHolder<Fluid, Fluid> MILK = DeferredHolder.create(Registries.FLUID, id("milk"));
    public static final DeferredHolder<Fluid, Fluid> FLOWING_MILK = DeferredHolder.create(Registries.FLUID, id("flowing_milk"));

    public static final DeferredHolder<net.minecraft.world.item.crafting.display.SlotDisplay.Type<?>, net.minecraft.world.item.crafting.display.SlotDisplay.Type<net.neoforged.neoforge.fluids.crafting.display.FluidSlotDisplay>> FLUID_SLOT_DISPLAY =
        DeferredHolder.create(Registries.SLOT_DISPLAY, id("fluid"));
    public static final DeferredHolder<net.minecraft.world.item.crafting.display.SlotDisplay.Type<?>, net.minecraft.world.item.crafting.display.SlotDisplay.Type<net.neoforged.neoforge.fluids.crafting.display.FluidStackSlotDisplay>> FLUID_STACK_SLOT_DISPLAY =
        DeferredHolder.create(Registries.SLOT_DISPLAY, id("fluid_stack"));
    public static final DeferredHolder<net.minecraft.world.item.crafting.display.SlotDisplay.Type<?>, net.minecraft.world.item.crafting.display.SlotDisplay.Type<net.neoforged.neoforge.fluids.crafting.display.FluidTagSlotDisplay>> FLUID_TAG_SLOT_DISPLAY =
        DeferredHolder.create(Registries.SLOT_DISPLAY, id("fluid_tag"));

    /** Called from SlotDisplays.bootstrap while the registry is open. */
    public static void keystone$registerFluidSlotDisplays(net.minecraft.core.Registry<net.minecraft.world.item.crafting.display.SlotDisplay.Type<?>> reg) {
        var fluid = new net.minecraft.world.item.crafting.display.SlotDisplay.Type<>(
            net.neoforged.neoforge.fluids.crafting.display.FluidSlotDisplay.MAP_CODEC,
            net.neoforged.neoforge.fluids.crafting.display.FluidSlotDisplay.STREAM_CODEC);
        var stack = new net.minecraft.world.item.crafting.display.SlotDisplay.Type<>(
            net.neoforged.neoforge.fluids.crafting.display.FluidStackSlotDisplay.MAP_CODEC,
            net.neoforged.neoforge.fluids.crafting.display.FluidStackSlotDisplay.STREAM_CODEC);
        var tag = new net.minecraft.world.item.crafting.display.SlotDisplay.Type<>(
            net.neoforged.neoforge.fluids.crafting.display.FluidTagSlotDisplay.MAP_CODEC,
            net.neoforged.neoforge.fluids.crafting.display.FluidTagSlotDisplay.STREAM_CODEC);
        net.minecraft.core.Registry.register(reg, id("fluid"), fluid);
        net.minecraft.core.Registry.register(reg, id("fluid_stack"), stack);
        net.minecraft.core.Registry.register(reg, id("fluid_tag"), tag);
    }

    private static boolean milk, mergedAttributeTooltips, properFilenameValidation;

    /** Registers NeoForge's milk fluid (neoforge:milk / flowing_milk, bucket = the milk bucket); call from a mod constructor. */
    public static synchronized void enableMilkFluid() {
        if (milk) return;
        milk = true;
        DeferredRegister types = DeferredRegister.create((net.minecraft.resources.ResourceKey) NeoForgeRegistries.Keys.FLUID_TYPES, MOD_ID);
        types.register("milk", () -> new FluidType(FluidType.Properties.create().descriptionId("fluid.neoforge.milk").density(1024).viscosity(1024)
            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL).sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
        DeferredRegister<Fluid> fluids = DeferredRegister.create(Registries.FLUID, MOD_ID);
        BaseFlowingFluid.Properties p = new BaseFlowingFluid.Properties(MILK_TYPE, MILK, FLOWING_MILK).bucket(() -> Items.MILK_BUCKET);
        fluids.register("milk", () -> new BaseFlowingFluid.Source(p));
        fluids.register("flowing_milk", () -> new BaseFlowingFluid.Flowing(p));
        types.register((net.neoforged.bus.api.IEventBus) null);
        fluids.register((net.neoforged.bus.api.IEventBus) null);
    }

    public static void enableMergedAttributeTooltips() { mergedAttributeTooltips = true; }
    public static boolean shouldMergeAttributeTooltips() { return mergedAttributeTooltips; }
    public static void enableProperFilenameValidation() { properFilenameValidation = true; }
    public static boolean getProperFilenameValidation() { return properFilenameValidation; }
}
