package net.neoforged.neoforge.fluids.crafting.display;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.display.DisplayContentsFactory;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.NeoForgeMod;

public record FluidTagSlotDisplay(TagKey<Fluid> tag) implements SlotDisplay {
    public static final MapCodec<FluidTagSlotDisplay> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        TagKey.codec(Registries.FLUID).fieldOf("tag").forGetter(FluidTagSlotDisplay::tag)
    ).apply(i, FluidTagSlotDisplay::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidTagSlotDisplay> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.fromCodecWithRegistries(TagKey.codec(Registries.FLUID)), FluidTagSlotDisplay::tag, FluidTagSlotDisplay::new);

    @Override public SlotDisplay.Type<FluidTagSlotDisplay> type() { return NeoForgeMod.FLUID_TAG_SLOT_DISPLAY.get(); }

    @Override
    public <T> Stream<T> resolve(ContextMap context, DisplayContentsFactory<T> factory) {
        if (factory instanceof ForFluidStacks<?> fluids) {
            @SuppressWarnings("unchecked")
            ForFluidStacks<T> f = (ForFluidStacks<T>) fluids;
            java.util.List<T> out = new java.util.ArrayList<>();
            BuiltInRegistries.FLUID.getTagOrEmpty(tag).forEach(h -> out.add(f.forStack(h)));
            return out.stream();
        }
        return Stream.empty();
    }
}
