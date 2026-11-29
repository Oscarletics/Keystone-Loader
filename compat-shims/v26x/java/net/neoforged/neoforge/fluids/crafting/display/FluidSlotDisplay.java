package net.neoforged.neoforge.fluids.crafting.display;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.display.DisplayContentsFactory;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.NeoForgeMod;

public record FluidSlotDisplay(Holder<Fluid> fluid) implements SlotDisplay {
    public static final MapCodec<FluidSlotDisplay> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BuiltInRegistries.FLUID.holderByNameCodec().fieldOf("fluid").forGetter(FluidSlotDisplay::fluid)
    ).apply(i, FluidSlotDisplay::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidSlotDisplay> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.holderRegistry(Registries.FLUID), FluidSlotDisplay::fluid, FluidSlotDisplay::new);

    @Override public SlotDisplay.Type<FluidSlotDisplay> type() { return NeoForgeMod.FLUID_SLOT_DISPLAY.get(); }

    @Override
    public <T> Stream<T> resolve(ContextMap context, DisplayContentsFactory<T> factory) {
        if (factory instanceof ForFluidStacks<?> fluids) {
            @SuppressWarnings("unchecked")
            ForFluidStacks<T> f = (ForFluidStacks<T>) fluids;
            return Stream.of(f.forStack(fluid));
        }
        return Stream.empty();
    }
}
