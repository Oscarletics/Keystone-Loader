package net.neoforged.neoforge.common.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Matches {@code base} but not {@code subtracted}. */
public record DifferenceIngredient(Ingredient base, Ingredient subtracted) implements ICustomIngredient {
    public static final MapCodec<DifferenceIngredient> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.fieldOf("base").forGetter(DifferenceIngredient::base),
            Ingredient.CODEC.fieldOf("subtracted").forGetter(DifferenceIngredient::subtracted)).apply(i, DifferenceIngredient::new));
    public static final IngredientType<DifferenceIngredient> TYPE = new IngredientType<>(CODEC);
    public static Ingredient of(Ingredient base, Ingredient subtracted) { return new DifferenceIngredient(base, subtracted).toVanilla(); }
    @Override public Stream<ItemStack> getItems() { return Stream.of(base.getItems()).filter(s -> !subtracted.test(s)); }
    @Override public boolean test(ItemStack s) { return base.test(s) && !subtracted.test(s); }
    @Override public boolean isSimple() { return false; }
    @Override public IngredientType<?> getType() { return TYPE; }
}
