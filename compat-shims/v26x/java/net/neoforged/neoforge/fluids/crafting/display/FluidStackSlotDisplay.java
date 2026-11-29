package net.neoforged.neoforge.fluids.crafting.display;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.display.DisplayContentsFactory;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidStackTemplate;

public record FluidStackSlotDisplay(FluidStackTemplate stack) implements SlotDisplay {
    public static final MapCodec<FluidStackSlotDisplay> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        FluidStackTemplate.MAP_CODEC.fieldOf("stack").forGetter(FluidStackSlotDisplay::stack)
    ).apply(i, FluidStackSlotDisplay::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidStackSlotDisplay> STREAM_CODEC = StreamCodec.composite(
        FluidStackTemplate.STREAM_CODEC, FluidStackSlotDisplay::stack, FluidStackSlotDisplay::new);

    @Override public SlotDisplay.Type<FluidStackSlotDisplay> type() { return NeoForgeMod.FLUID_STACK_SLOT_DISPLAY.get(); }

    @Override
    public <T> Stream<T> resolve(ContextMap context, DisplayContentsFactory<T> factory) {
        if (factory instanceof ForFluidStacks<?> fluids) {
            @SuppressWarnings("unchecked")
            ForFluidStacks<T> f = (ForFluidStacks<T>) fluids;
            return Stream.of(f.forStack(stack.create()));
        }
        return Stream.empty();
    }
}
