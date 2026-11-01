package dev.keystone.compat.neoforge;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Members NeoForge patches into vanilla classes. The converter points a NeoForge mod's references to them here
 * (see {@code PatchedMembers} in the loader).
 */
public final class Patched {
    private Patched() {}
    public static final Codec<List<Ingredient>> INGREDIENT_LIST_CODEC = Ingredient.CODEC.listOf();
    public static final Codec<List<Ingredient>> INGREDIENT_LIST_CODEC_NONEMPTY = Ingredient.CODEC_NONEMPTY.listOf();
    /** NeoForge's {@code CreativeModeTab.builder()}: a tab placed by registration order. */
    public static net.minecraft.world.item.CreativeModeTab.Builder creativeTabBuilder() { return net.minecraft.world.item.CreativeModeTab.builder(net.minecraft.world.item.CreativeModeTab.Row.TOP, 0); }
    // CreativeModeTab.Builder ordering and look, added by NeoForge; Keystone keeps vanilla placement
    public static net.minecraft.world.item.CreativeModeTab.Builder withTabsBefore(net.minecraft.world.item.CreativeModeTab.Builder b, net.minecraft.resources.ResourceKey<?>[] k) { return b; }
    public static net.minecraft.world.item.CreativeModeTab.Builder withTabsAfter(net.minecraft.world.item.CreativeModeTab.Builder b, net.minecraft.resources.ResourceKey<?>[] k) { return b; }
    public static net.minecraft.world.item.CreativeModeTab.Builder withTabsBefore(net.minecraft.world.item.CreativeModeTab.Builder b, net.minecraft.resources.ResourceLocation[] k) { return b; }
    public static net.minecraft.world.item.CreativeModeTab.Builder withTabsAfter(net.minecraft.world.item.CreativeModeTab.Builder b, net.minecraft.resources.ResourceLocation[] k) { return b; }
    public static net.minecraft.world.item.CreativeModeTab.Builder withSearchBar(net.minecraft.world.item.CreativeModeTab.Builder b) { return b; }
    public static net.minecraft.world.item.CreativeModeTab.Builder withSearchBar(net.minecraft.world.item.CreativeModeTab.Builder b, int w) { return b; }
    public static net.minecraft.world.item.CreativeModeTab.Builder withBackgroundLocation(net.minecraft.world.item.CreativeModeTab.Builder b, net.minecraft.resources.ResourceLocation l) { return b; }
    public static java.util.Set<net.minecraft.world.level.block.Block> getValidBlocks(net.minecraft.world.level.block.entity.BlockEntityType<?> t) { return t.validBlocks; }
}
