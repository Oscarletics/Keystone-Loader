package dev.keystone.compat.neoforge;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.*;
import java.util.*;
import java.util.stream.Stream;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.*;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * NeoForge custom ingredients on a vanilla game. A custom ingredient is stored as the single value of a vanilla
 * {@link Ingredient}; its JSON form ({@code {"type": "<id>", ...}}) is read through a wrapper around Ingredient's codecs,
 * and {@link Ingredient#test} asks the custom ingredient directly (see IngredientMixin).
 */
public final class CustomIngredients {
    private CustomIngredients() {}

    /** The vanilla value holding a custom ingredient; its item list is what clients and recipe viewers see. */
    public static final class Value implements Ingredient.Value {
        public final ICustomIngredient custom;
        private List<ItemStack> items;
        Value(ICustomIngredient c) { custom = c; }
        @Override public Collection<ItemStack> getItems() {
            if (items == null) items = custom.getItems().filter(s -> !s.isEmpty()).toList();
            return items;
        }
    }

    public static Ingredient wrap(ICustomIngredient c) { return new Ingredient(Stream.of(new Value(c))); }

    /** @return the custom ingredient inside, or null for a plain one */
    public static ICustomIngredient custom(Ingredient i) {
        // Read through the mixin (IngredientAccess): Ingredient.values is private and Ingredient.Value is not public in the
        // plain game, and nothing widens them unless a converted mod needs it. Compare class names so a plain
        // ingredient never makes the JVM load our Value class (which implements the non-public interface).
        Object[] v = ((IngredientAccess) (Object) i).keystone$values();
        return v.length == 1 && v[0] != null && v[0].getClass().getName().equals("dev.keystone.compat.neoforge.CustomIngredients$Value") ? ((Value) v[0]).custom : null;
    }
    public static boolean isSimple(Ingredient i) { ICustomIngredient c = custom(i); return c == null || c.isSimple(); }

    /** Called by IngredientMixin: a custom ingredient's own test, or null to use vanilla's. */
    public static Boolean test(Ingredient i, ItemStack s) { ICustomIngredient c = custom(i); return c == null ? null : (s != null && c.test(s)); }

    public static MapCodec<List<Ingredient>> listField(String name, String alias) {
        Codec<List<Ingredient>> list = Ingredient.CODEC_NONEMPTY.listOf();
        if (name.equals(alias)) return list.fieldOf(name);
        return Codec.mapEither(list.fieldOf(name), list.fieldOf(alias)).xmap(e -> e.map(a -> a, b -> b), com.mojang.datafixers.util.Either::left);
    }

    @SuppressWarnings("unchecked")
    private static IngredientType<ICustomIngredient> type(ResourceLocation id) {
        Object t = ((Registry<Object>) NeoForgeRegistries.INGREDIENT_TYPES).get(id);
        return t instanceof IngredientType<?> it ? (IngredientType<ICustomIngredient>) it : null;
    }

    /** Wraps one of Ingredient's codecs so it also reads and writes custom ingredients. */
    public static Codec<Ingredient> wrapCodec(Codec<Ingredient> vanilla) {
        return new Codec<>() {
            @Override public <T> DataResult<Pair<Ingredient, T>> decode(DynamicOps<T> ops, T input) {
                // an array mixing plain and custom entries is a compound ingredient (as on NeoForge)
                Optional<java.util.stream.Stream<T>> list = ops.getStream(input).result();
                if (list.isPresent()) {
                    List<T> els = list.get().toList();
                    boolean custom = false;
                    for (T el : els) { Optional<MapLike<T>> m = ops.getMap(el).result(); if (m.isPresent() && m.get().get("type") != null) custom = true; }
                    if (custom) {
                        List<Ingredient> parts = new ArrayList<>();
                        for (T el : els) {
                            DataResult<Pair<Ingredient, T>> r = decode(ops, el);
                            if (r.error().isPresent()) return DataResult.error(() -> r.error().get().message());
                            parts.add(r.result().get().getFirst());
                        }
                        return DataResult.success(Pair.of(CompoundIngredient.of(parts.toArray(Ingredient[]::new)), input));
                    }
                }
                DataResult<MapLike<T>> map = ops.getMap(input);
                if (map.result().isPresent()) {
                    T typeEl = map.result().get().get("type");
                    if (typeEl != null) {
                        Optional<String> id = ops.getStringValue(typeEl).result();
                        if (id.isPresent()) {
                            ResourceLocation rl = ResourceLocation.tryParse(id.get());
                            IngredientType<ICustomIngredient> t = rl == null ? null : type(rl);
                            if (t == null) return DataResult.error(() -> "Unknown ingredient type " + id.get());
                            return t.codec().decode(ops, map.result().get()).map(c -> Pair.of(wrap(c), input));
                        }
                    }
                }
                return vanilla.decode(ops, input);
            }
            @Override public <T> DataResult<T> encode(Ingredient in, DynamicOps<T> ops, T prefix) {
                ICustomIngredient c = custom(in);
                if (c == null) return vanilla.encode(in, ops, prefix);
                @SuppressWarnings("unchecked") MapCodec<ICustomIngredient> mc = (MapCodec<ICustomIngredient>) (MapCodec<?>) c.getType().codec();
                ResourceLocation id = ((Registry<Object>) (Registry<?>) NeoForgeRegistries.INGREDIENT_TYPES).getKey(c.getType());
                if (id == null) return DataResult.error(() -> "Unregistered ingredient type " + c.getType());
                return mc.encode(c, ops, ops.mapBuilder().add("type", ops.createString(id.toString()))).build(prefix);
            }
        };
    }

    private static boolean registered;
    /** Registers NeoForge's built-in ingredient types. */
    @SuppressWarnings("unchecked")
    public static synchronized void registerBuiltins() {
        if (registered) return; registered = true;
        Registry<Object> r = (Registry<Object>) NeoForgeRegistries.INGREDIENT_TYPES;
        Registry.register(r, ResourceLocation.fromNamespaceAndPath("neoforge", "compound"), CompoundIngredient.TYPE);
        Registry.register(r, ResourceLocation.fromNamespaceAndPath("neoforge", "difference"), DifferenceIngredient.TYPE);
        Registry.register(r, ResourceLocation.fromNamespaceAndPath("neoforge", "intersection"), IntersectionIngredient.TYPE);
    }
}
