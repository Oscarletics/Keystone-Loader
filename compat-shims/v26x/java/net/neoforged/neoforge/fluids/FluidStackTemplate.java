package net.neoforged.neoforge.fluids;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.Fluid;

/** An immutable fluid + amount + component patch (the fluid counterpart of ItemStackTemplate). */
@dev.keystone.compat.StubRest
public record FluidStackTemplate(Holder<Fluid> fluid, int amount, DataComponentPatch components) implements FluidInstance {
    public static final MapCodec<FluidStackTemplate> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BuiltInRegistries.FLUID.holderByNameCodec().fieldOf("id").forGetter(FluidStackTemplate::fluid),
        ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(FluidStackTemplate::amount),
        DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(FluidStackTemplate::components)
    ).apply(i, FluidStackTemplate::new));
    public static final Codec<FluidStackTemplate> CODEC = MAP_CODEC.codec();
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidStackTemplate> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.holderRegistry(Registries.FLUID), FluidStackTemplate::fluid,
        ByteBufCodecs.VAR_INT, FluidStackTemplate::amount,
        DataComponentPatch.STREAM_CODEC, FluidStackTemplate::components, FluidStackTemplate::new);
    public FluidStackTemplate(Holder<Fluid> fluid, int amount) { this(fluid, amount, DataComponentPatch.EMPTY); }
    public FluidStackTemplate(Fluid fluid, int amount, DataComponentPatch patch) { this(fluid.builtInRegistryHolder(), amount, patch); }
    public FluidStackTemplate(Fluid fluid, int amount) { this(fluid.builtInRegistryHolder(), amount, DataComponentPatch.EMPTY); }
    public static FluidStackTemplate fromNonEmptyStack(FluidStack s) {
        if (s.isEmpty()) throw new IllegalArgumentException("Empty fluid stack");
        return new FluidStackTemplate(s.getFluidHolder(), s.getAmount(), s.getComponentsPatch());
    }
    public FluidStackTemplate withAmount(int a) { return new FluidStackTemplate(fluid, a, components); }
    public FluidStack create() { return new FluidStack(fluid, amount, components); }
    public FluidStack apply(DataComponentPatch p) { FluidStack s = create(); s.applyComponents(p); return s; }
    public FluidStack apply(int a, DataComponentPatch p) { FluidStack s = new FluidStack(fluid, a, components); s.applyComponents(p); return s; }
    @Override public Holder<Fluid> typeHolder() { return fluid; }
    @Override public <T> T get(DataComponentType<? extends T> type) {
        return components.get(net.minecraft.core.component.DataComponentMap.EMPTY, type);
    }
    public static Codec<FluidStackTemplate> fixedAmountCodec(int amount) {
        return RecordCodecBuilder.create(i -> i.group(
            BuiltInRegistries.FLUID.holderByNameCodec().fieldOf("id").forGetter(FluidStackTemplate::fluid),
            DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(FluidStackTemplate::components)
        ).apply(i, (f, c) -> new FluidStackTemplate(f, amount, c)));
    }
}
