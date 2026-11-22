package dev.keystone.compat.neoforge;

import java.lang.reflect.Field;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * Members NeoForge 26.x patches into vanilla classes that need no mixin; the converter points calls here (see
 * PatchedMembers, "Patched26." targets are 26.x only). Plus helpers for the 26.x extension interfaces.
 */
public final class Patched26 {
    /** NeoForge's {@code new Ingredient(ICustomIngredient)}. */
    public static net.minecraft.world.item.crafting.Ingredient customIngredient(net.neoforged.neoforge.common.crafting.ICustomIngredient c) { return CustomIngredients.wrap(c); }

    private Patched26() {}

    /** NeoForge's BlockItem.getPlaceSound(state, level, pos, player), added to BlockItem by BlockItemExtMixin. */
    public interface PlaceSound { SoundEvent getPlaceSound(BlockState state, Level level, BlockPos pos, Player player); }

    // ---- Holder (IHolderExtension) ----
    public static <T> ResourceKey<T> holderKey(Holder<T> h) { return h.unwrapKey().orElse(null); }
    public static <T> Holder<T> holderDelegate(Holder<T> h) { return h; }

    // ---- PacketFlow (IPacketFlowExtension) ----
    public static boolean isClientbound(PacketFlow f) { return f == PacketFlow.CLIENTBOUND; }
    public static boolean isServerbound(PacketFlow f) { return f == PacketFlow.SERVERBOUND; }

    /** NeoForge's TagKey.getName(): the tag's translatable name ("tag.item.c.ingots"), falling back to "#id". */
    public static Component tagName(TagKey<?> t) {
        Identifier reg = t.registry().identifier(), id = t.location();
        StringBuilder key = new StringBuilder("tag.");
        if (!reg.getNamespace().equals("minecraft")) key.append(reg.getNamespace()).append('.');
        key.append(reg.getPath().replace('/', '.')).append('.').append(id.getNamespace()).append('.').append(id.getPath().replace('/', '.'));
        return Component.translatableWithFallback(key.toString(), "#" + id);
    }

    /** NeoForge's DyeColor.getColor(stack): the dye an item is (vanilla dye item, or a c:dyes/&lt;colour&gt; tag), else null. */
    public static DyeColor dyeColorOf(ItemStack stack) {
        DyeColor own = stack.get(net.minecraft.core.component.DataComponents.DYE);
        if (own != null) return own;
        for (DyeColor c : DyeColor.values())
            if (stack.is(TagKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.fromNamespaceAndPath("c", "dyes/" + c.getSerializedName())))) return c;
        return null;
    }

    /** NeoForge's BoneMealItem.applyBonemeal(stack, level, pos, player): vanilla's growCrop. */
    public static boolean applyBonemeal(ItemStack stack, Level level, BlockPos pos, Player player) { return BoneMealItem.growCrop(stack, level, pos); }

    /** NeoForge's Item.TooltipContext.level(): the level a context was made from (TooltipContext.of(level)), else null. */
    public static Level tooltipLevel(Item.TooltipContext ctx) {
        Field f = TOOLTIP_LEVEL.get(ctx.getClass());
        try { return f == null ? null : (Level) f.get(ctx); } catch (IllegalAccessException e) { return null; }
    }
    private static final ClassValue<Field> TOOLTIP_LEVEL = new ClassValue<>() {
        @Override protected Field computeValue(Class<?> c) {
            for (Field f : c.getDeclaredFields()) if (Level.class.isAssignableFrom(f.getType())) { try { f.setAccessible(true); return f; } catch (RuntimeException e) { return null; } }
            return null;
        }
    };

    /** NeoForge's ValueOutput.store(CompoundTag): every entry of the tag written into the output. */
    public static void valueOutputStore(ValueOutput out, CompoundTag tag) { for (String k : tag.keySet()) out.store(k, ExtraCodecs.NBT, tag.get(k)); }

    /** NeoForge's LootContext.getQueriedLootTableId(): the table being rolled (known while global loot modifiers run). */
    public static Identifier queriedLootTableId(LootContext ctx) { return GlobalLoot.currentTable(); }
    /** NeoForge's LootPool.Builder.name(String): vanilla pools have no names, so it is ignored. */
    public static LootPool.Builder lootPoolName(LootPool.Builder b, String name) { return b; }

    /** NeoForge's ItemStack.update(Supplier&lt;DataComponentType&gt;, default, updater). */
    @SuppressWarnings("unchecked")
    public static Object itemUpdate(ItemStack s, Supplier<?> type, Object dflt, UnaryOperator<?> f) {
        return s.update((DataComponentType<Object>) type.get(), dflt, (UnaryOperator<Object>) f);
    }

    /** NeoForge's ItemAbility checks answered from vanilla's tool kinds (26.x tools are tags and components). */
    public static boolean vanillaCanPerformAction(ItemInstance s, ItemAbility a) {
        String n = a.name();
        Holder<Item> h = s.typeHolder();
        Item i = h.value();
        if (n.startsWith("axe_")) return h.is(ItemTags.AXES);
        if (n.startsWith("pickaxe_")) return h.is(ItemTags.PICKAXES);
        if (n.startsWith("shovel_")) return h.is(ItemTags.SHOVELS);
        if (n.startsWith("hoe_") || n.equals("till")) return h.is(ItemTags.HOES);
        if (n.startsWith("sword_")) return h.is(ItemTags.SWORDS);
        if (n.startsWith("shears_")) return i instanceof net.minecraft.world.item.ShearsItem;
        if (n.equals("shield_block")) return i instanceof net.minecraft.world.item.ShieldItem;
        if (n.equals("fishing_rod_cast")) return i instanceof net.minecraft.world.item.FishingRodItem;
        if (n.equals("trident_throw")) return i instanceof net.minecraft.world.item.TridentItem;
        if (n.equals("brush_brush")) return i instanceof net.minecraft.world.item.BrushItem;
        return false;
    }

    /** Vanilla fire odds of a block: spread (ignite) or flammability (burn). */
    public static int fireOdds(BlockState state, boolean spread) {
        FireBlock fire = (FireBlock) Blocks.FIRE;
        dev.keystone.compat.mixin.neo.FireBlockAccessor a = (dev.keystone.compat.mixin.neo.FireBlockAccessor) fire;
        return spread ? a.keystone$igniteOdds(state) : a.keystone$burnOdds(state);
    }

    /**
     * NeoForge's tool conversions (strip, flatten, till). 26.x makes them data-driven block transformers on the tool
     * item, which mods do not query through NeoForge; Keystone answers null (no conversion known) so callers fall back.
     */
    public static BlockState toolModifiedState(BlockState state, UseOnContext ctx, ItemAbility ability) { return null; }
}
