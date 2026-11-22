package net.neoforged.neoforge.fluids;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Fluid stack: fluid, amount and data components (Keystone's implementation; rarer members are generated stubs). */
@dev.keystone.compat.StubRest
public final class FluidStack implements FluidInstance {
    private static final Codec<Holder<Fluid>> FLUID_NON_EMPTY = BuiltInRegistries.FLUID.holderByNameCodec()
        .validate(h -> h.value() == Fluids.EMPTY ? com.mojang.serialization.DataResult.error(() -> "Fluid must not be minecraft:empty") : com.mojang.serialization.DataResult.success(h));

    public static final Codec<FluidStack> CODEC = Codec.lazyInitialized(() -> RecordCodecBuilder.create(i -> i.group(
        FLUID_NON_EMPTY.fieldOf("id").forGetter(FluidStack::getFluidHolder),
        ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(FluidStack::getAmount),
        DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(FluidStack::getComponentsPatch)
    ).apply(i, FluidStack::new)));
    public static final Codec<FluidStack> OPTIONAL_CODEC = ExtraCodecs.optionalEmptyMap(CODEC)
        .xmap(o -> o.orElse(FluidStack.EMPTY), s -> s.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(s));

    public static Codec<FluidStack> fixedAmountCodec(int amount) {
        return Codec.lazyInitialized(() -> RecordCodecBuilder.create(i -> i.group(
            FLUID_NON_EMPTY.fieldOf("id").forGetter(FluidStack::getFluidHolder),
            DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(FluidStack::getComponentsPatch)
        ).apply(i, (f, p) -> new FluidStack(f, amount, p))));
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidStack> OPTIONAL_STREAM_CODEC = new StreamCodec<>() {
        private final StreamCodec<RegistryFriendlyByteBuf, Holder<Fluid>> fluid = ByteBufCodecs.holderRegistry(Registries.FLUID);
        public FluidStack decode(RegistryFriendlyByteBuf b) {
            int n = b.readVarInt();
            if (n <= 0) return EMPTY;
            Holder<Fluid> f = fluid.decode(b);
            return new FluidStack(f, n, DataComponentPatch.STREAM_CODEC.decode(b));
        }
        public void encode(RegistryFriendlyByteBuf b, FluidStack s) {
            if (s.isEmpty()) { b.writeVarInt(0); return; }
            b.writeVarInt(s.getAmount());
            fluid.encode(b, s.getFluidHolder());
            DataComponentPatch.STREAM_CODEC.encode(b, s.getComponentsPatch());
        }
    };
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidStack> STREAM_CODEC = OPTIONAL_STREAM_CODEC;

    public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, 0);

    private final Fluid fluid; private int amount; private final PatchedDataComponentMap components;

    public FluidStack(Fluid f, int a) { this(f, a, new PatchedDataComponentMap(DataComponentMap.EMPTY)); }
    public FluidStack(Holder<Fluid> f, int a) { this(f.value(), a); }
    public FluidStack(Holder<Fluid> f, int a, DataComponentPatch patch) { this(f.value(), a, PatchedDataComponentMap.fromPatch(DataComponentMap.EMPTY, patch)); }
    private FluidStack(Fluid f, int a, PatchedDataComponentMap c) { fluid = f; amount = a; components = c; }

    public Fluid getFluid() { return isEmpty() ? Fluids.EMPTY : fluid; }
    public Holder<Fluid> getFluidHolder() { return getFluid().builtInRegistryHolder(); }
    public int getAmount() { return isEmpty() ? 0 : amount; }
    public void setAmount(int a) { amount = a; }
    public void grow(int a) { amount += a; }
    public void shrink(int a) { amount -= a; }
    public void limitSize(int max) { if (amount > max) amount = max; }
    public boolean isEmpty() { return amount <= 0 || fluid == Fluids.EMPTY; }
    public FluidStack copy() { return isEmpty() ? EMPTY : new FluidStack(fluid, amount, components.copy()); }
    public FluidStack copyWithAmount(int a) { if (isEmpty()) return EMPTY; FluidStack s = copy(); s.amount = a; return s; }
    public FluidStack split(int a) { int n = Math.min(a, amount); FluidStack s = copyWithAmount(n); shrink(n); return s; }
    public boolean is(Fluid f) { return getFluid().isSame(f); }
    public boolean is(Holder<Fluid> h) { return is(h.value()); }
    public boolean is(net.minecraft.tags.TagKey<Fluid> t) { return getFluid().is(t); }

    public DataComponentMap getComponents() { return components; }
    public DataComponentPatch getComponentsPatch() { return isEmpty() ? DataComponentPatch.EMPTY : components.asPatch(); }
    public <T> T get(DataComponentType<? extends T> t) { return components.get(t); }
    public <T> T getOrDefault(DataComponentType<? extends T> t, T d) { return components.getOrDefault(t, d); }
    public boolean has(DataComponentType<?> t) { return components.has(t); }
    public <T> T set(DataComponentType<T> t, T v) { return components.set(t, v); }
    public <T> T remove(DataComponentType<? extends T> t) { return components.remove(t); }
    public void applyComponents(DataComponentPatch p) { components.applyPatch(p); }

    public String getDescriptionId() {
        net.minecraft.resources.Identifier id = BuiltInRegistries.FLUID.getKey(getFluid());
        return "block." + id.getNamespace() + "." + id.getPath().replace("flowing_", "");
    }
    public Component getHoverName() { return Component.translatable(getDescriptionId()); }

    public java.util.List<Component> getTooltipLines(net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.entity.player.Player player, net.minecraft.world.item.TooltipFlag flag) {
        var display = getOrDefault(net.minecraft.core.component.DataComponents.TOOLTIP_DISPLAY, net.minecraft.world.item.component.TooltipDisplay.DEFAULT);
        if (!flag.isCreative() && display.hideTooltip()) return java.util.List.of();
        java.util.List<Component> list = new java.util.ArrayList<>();
        list.add(getHoverName());
        if (flag.isAdvanced()) {
            list.add(Component.literal(BuiltInRegistries.FLUID.getKey(getFluid()).toString()).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            int n = components.size();
            if (n > 0) list.add(Component.translatable("item.components", n).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
        return list;
    }

    public static boolean isSameFluid(FluidStack a, FluidStack b) { return a.getFluid() == b.getFluid(); }
    public static boolean isSameFluidSameComponents(FluidStack a, FluidStack b) { return isSameFluid(a, b) && Objects.equals(a.components, b.components); }
    public static boolean matches(FluidStack a, FluidStack b) { return a == b || a.getAmount() == b.getAmount() && isSameFluidSameComponents(a, b); }
    public static int hashFluidAndComponents(FluidStack s) { return 31 * s.getFluid().hashCode() + s.components.hashCode(); }
    @Override public String toString() { return getAmount() + " " + BuiltInRegistries.FLUID.getKey(getFluid()); }

    @Override public Holder<Fluid> typeHolder() { return getFluidHolder(); }
    @Override public int amount() { return getAmount(); }
    @Override public FluidType getFluidType() { return dev.keystone.compat.neoforge.FluidTypes.of(getFluid()); }
    public boolean isComponentsPatchEmpty() { return getComponentsPatch().isEmpty(); }
    public DataComponentMap immutableComponents() { return components.toImmutableMap(); }
    public FluidStack copyAndClear() { FluidStack s = copy(); amount = 0; return s; }
    public FluidStack transmuteCopy(Fluid f) { return transmuteCopy(f, getAmount()); }
    public FluidStack transmuteCopy(Fluid f, int a) { return isEmpty() ? EMPTY : new FluidStack(f.builtInRegistryHolder(), a, getComponentsPatch()); }
    public static boolean matches(FluidStack a, FluidStackTemplate t) { return a.getAmount() == t.amount() && isSameFluidSameComponents(a, t); }
    public static boolean isSameFluid(FluidStack a, FluidStackTemplate t) { return a.getFluid() == t.fluid().value(); }
    public static boolean isSameFluidSameComponents(FluidStack a, FluidStackTemplate t) { return isSameFluid(a, t) && a.getComponentsPatch().equals(t.components()); }
    public void applyComponents(DataComponentMap m) { components.setAll(m); }
    public <T> T set(net.minecraft.core.component.TypedDataComponent<T> c) { return components.set(c); }
}
