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
    // NeoForge's XTags.create(ResourceLocation)
    public static net.minecraft.tags.TagKey<?> tagBlockTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, id); }
    public static net.minecraft.tags.TagKey<?> tagItemTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, id); }
    public static net.minecraft.tags.TagKey<?> tagEntityTypeTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, id); }
    public static net.minecraft.tags.TagKey<?> tagFluidTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.FLUID, id); }
    public static net.minecraft.tags.TagKey<?> tagBiomeTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BIOME, id); }
    public static net.minecraft.tags.TagKey<?> tagDamageTypeTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, id); }
    public static net.minecraft.tags.TagKey<?> tagEnchantmentTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT, id); }
    public static net.minecraft.tags.TagKey<?> tagStructureTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE, id); }
    public static net.minecraft.tags.TagKey<?> tagPoiTypeTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.POINT_OF_INTEREST_TYPE, id); }
    public static net.minecraft.tags.TagKey<?> tagGameEventTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.GAME_EVENT, id); }
    public static net.minecraft.tags.TagKey<?> tagBannerPatternTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BANNER_PATTERN, id); }
    public static net.minecraft.tags.TagKey<?> tagInstrumentTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.INSTRUMENT, id); }
    public static net.minecraft.tags.TagKey<?> tagPaintingVariantTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.PAINTING_VARIANT, id); }
    public static net.minecraft.tags.TagKey<?> tagCatVariantTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.CAT_VARIANT, id); }
    public static net.minecraft.tags.TagKey<?> tagFlatLevelGeneratorPresetTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.FLAT_LEVEL_GENERATOR_PRESET, id); }
    public static net.minecraft.tags.TagKey<?> tagWorldPresetTags(net.minecraft.resources.ResourceLocation id) { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.WORLD_PRESET, id); }
    public static net.minecraft.world.item.ItemStack getCraftingRemainingItem(net.minecraft.world.item.ItemStack s) { // not26x
        net.minecraft.world.item.Item r = s.getItem().getCraftingRemainingItem(); return r == null ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(r); // not26x
    } // not26x
    public static boolean hasCraftingRemainingItem(net.minecraft.world.item.ItemStack s) { return s.getItem().hasCraftingRemainingItem(); } // not26x
    // food and effects NeoForge patches in // not26x
    public static net.minecraft.world.food.FoodProperties.Builder foodEffect(net.minecraft.world.food.FoodProperties.Builder b, java.util.function.Supplier<net.minecraft.world.effect.MobEffectInstance> e, float p) { return b.effect(e.get(), p); } // not26x
    public static net.minecraft.world.food.FoodProperties getFoodProperties(net.minecraft.world.item.Item i, net.minecraft.world.item.ItemStack s, net.minecraft.world.entity.LivingEntity e) { return s.get(net.minecraft.core.component.DataComponents.FOOD); } // not26x
    public static net.minecraft.world.food.FoodProperties getFoodProperties(net.minecraft.world.item.ItemStack s, net.minecraft.world.entity.LivingEntity e) { return s.get(net.minecraft.core.component.DataComponents.FOOD); } // not26x
    /** NeoForge's effect cures (milk, totem, ...); Keystone has none, so nothing cures a modded effect specially. */ // not26x
    private static final java.util.Map<net.minecraft.world.effect.MobEffectInstance, java.util.Set<Object>> CURES = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>()); // not26x
    /** NeoForge's default cures (milk and totem for every effect, honey for poison), kept per instance so mods can edit them. */ // not26x
    public static java.util.Set<Object> getCures(net.minecraft.world.effect.MobEffectInstance i) { // not26x
        return CURES.computeIfAbsent(i, k -> { // not26x
            java.util.Set<Object> s = new java.util.HashSet<>(); // not26x
            s.add(net.neoforged.neoforge.common.EffectCures.MILK); // not26x
            s.add(net.neoforged.neoforge.common.EffectCures.PROTECTED_BY_TOTEM); // not26x
            if (k.getEffect().is(net.minecraft.world.effect.MobEffects.POISON)) s.add(net.neoforged.neoforge.common.EffectCures.HONEY); // not26x
            return s; // not26x
        }); // not26x
    } // not26x
    public static boolean isAreaLoaded(net.minecraft.server.level.ServerLevel l, net.minecraft.core.BlockPos c, int r) { return l.hasChunksAt(c.offset(-r, -r, -r), c.offset(r, r, r)); }
    /** A mod item's own {@code canPerformAction(ItemStack, ItemAbility)} override (NeoForge's IItemExtension method), if any. */
    private static final ClassValue<java.lang.reflect.Method> OWN_ABILITY = new ClassValue<>() {
        @Override protected java.lang.reflect.Method computeValue(Class<?> c) {
            for (Class<?> k = c; k != null && k != net.minecraft.world.item.Item.class; k = k.getSuperclass())
                try { java.lang.reflect.Method m = k.getDeclaredMethod("canPerformAction", net.minecraft.world.item.ItemStack.class, net.neoforged.neoforge.common.ItemAbility.class); m.setAccessible(true); return m; } catch (NoSuchMethodException ignored) {}
            return null;
        }
    };
    /** NeoForge's {@code ItemStack.canPerformAction}: the item's own override, else answered from the vanilla tool class. */
    public static boolean canPerformAction(net.minecraft.world.item.ItemStack s, net.neoforged.neoforge.common.ItemAbility a) {
        net.minecraft.world.item.Item i = s.getItem(); String n = a.name();
        java.lang.reflect.Method own = OWN_ABILITY.get(i.getClass());
        if (own != null) try { return (Boolean) own.invoke(i, s, a); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
        if (n.startsWith("axe_")) return i instanceof net.minecraft.world.item.AxeItem; // not26x
        //26x if (n.startsWith("axe_")) return s.is(net.minecraft.tags.ItemTags.AXES);
        if (n.startsWith("pickaxe_")) return i instanceof net.minecraft.world.item.PickaxeItem; // not26x
        //26x if (n.startsWith("pickaxe_")) return s.is(net.minecraft.tags.ItemTags.PICKAXES);
        if (n.startsWith("shovel_")) return i instanceof net.minecraft.world.item.ShovelItem; // not26x
        //26x if (n.startsWith("shovel_")) return s.is(net.minecraft.tags.ItemTags.SHOVELS);
        if (n.startsWith("hoe_") || n.equals("till")) return i instanceof net.minecraft.world.item.HoeItem; // not26x
        //26x if (n.startsWith("hoe_") || n.equals("till")) return s.is(net.minecraft.tags.ItemTags.HOES);
        if (n.startsWith("sword_")) return i instanceof net.minecraft.world.item.SwordItem; // not26x
        //26x if (n.startsWith("sword_")) return s.is(net.minecraft.tags.ItemTags.SWORDS);
        if (n.startsWith("shears_")) return i instanceof net.minecraft.world.item.ShearsItem;
        if (n.equals("shield_block")) return i instanceof net.minecraft.world.item.ShieldItem;
        if (n.equals("fishing_rod_cast")) return i instanceof net.minecraft.world.item.FishingRodItem;
        if (n.equals("trident_throw")) return i instanceof net.minecraft.world.item.TridentItem;
        if (n.equals("brush_brush")) return i instanceof net.minecraft.world.item.BrushItem;
        return false;
    }
    /** NeoForge's {@code Properties.lootFrom(Supplier<Block>)}: vanilla dropsLike when the block is already available. */ // not26x
    public static net.minecraft.world.level.block.state.BlockBehaviour.Properties lootFrom(net.minecraft.world.level.block.state.BlockBehaviour.Properties p, java.util.function.Supplier<? extends net.minecraft.world.level.block.Block> b) { // not26x
        try { return p.dropsLike(b.get()); } catch (RuntimeException notYet) { return p; } // not26x
    } // not26x
    /** NeoForge's {@code FenceGateBlock(Properties, open, close)}: an unregistered wood type carrying the sounds. */
    public static net.minecraft.world.level.block.state.properties.WoodType fenceGateSounds(net.minecraft.sounds.SoundEvent open, net.minecraft.sounds.SoundEvent close) {
        return new net.minecraft.world.level.block.state.properties.WoodType("keystone_compat", net.minecraft.world.level.block.state.properties.BlockSetType.OAK,
            net.minecraft.world.level.block.SoundType.WOOD, net.minecraft.world.level.block.SoundType.HANGING_SIGN, close, open);
    }
    public static final Codec<List<Ingredient>> INGREDIENT_LIST_CODEC = Ingredient.CODEC.listOf();
    public static final Codec<List<Ingredient>> INGREDIENT_LIST_CODEC_NONEMPTY = Ingredient.CODEC_NONEMPTY.listOf(); // not26x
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
    // NeoForge's send(CustomPacketPayload) on server connections
    public static void send(net.minecraft.server.network.ServerGamePacketListenerImpl l, net.minecraft.network.protocol.common.custom.CustomPacketPayload p) { l.send(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(p)); }
    public static void send(net.minecraft.server.network.ServerCommonPacketListenerImpl l, net.minecraft.network.protocol.common.custom.CustomPacketPayload p) { l.send(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(p)); }
    // NeoForge's channel queries: Keystone negotiates no channels, so a payload is assumed to be understood
    public static boolean hasChannel(net.minecraft.server.network.ServerGamePacketListenerImpl l, Object payloadOrId) { return true; }
    public static boolean hasChannel(net.minecraft.server.network.ServerCommonPacketListenerImpl l, Object payloadOrId) { return true; }
    public static net.minecraft.nbt.CompoundTag getPersistentData(net.minecraft.world.entity.Entity e) { return ((PersistentDataHolder) e).keystone$persistentData(); } // not26x
    // NeoForge's getCapability on levels, entities and stacks
    public static Object getCapability(net.minecraft.world.level.Level l, net.neoforged.neoforge.capabilities.BlockCapability c, net.minecraft.core.BlockPos p, Object ctx) { return c.getCapability(l, p, null, null, ctx); } // not26x
    public static Object getCapability(net.minecraft.world.level.Level l, net.neoforged.neoforge.capabilities.BlockCapability c, net.minecraft.core.BlockPos p, net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.block.entity.BlockEntity be, Object ctx) { return c.getCapability(l, p, s, be, ctx); } // not26x
    public static Object getCapability(net.minecraft.world.entity.Entity e, net.neoforged.neoforge.capabilities.EntityCapability c, Object ctx) { return c.getCapability(e, ctx); } // not26x
    public static Object getCapability(net.minecraft.world.entity.Entity e, net.neoforged.neoforge.capabilities.EntityCapability c) { return c.getCapability(e, null); } // not26x
    public static Object getCapability(net.minecraft.world.item.ItemStack s, net.neoforged.neoforge.capabilities.ItemCapability c, Object ctx) { return c.getCapability(s, ctx); } // not26x
    public static Object getCapability(net.minecraft.world.item.ItemStack s, net.neoforged.neoforge.capabilities.ItemCapability c) { return c.getCapability(s, null); } // not26x
    public static boolean isMultipartEntity(net.minecraft.world.entity.Entity e) { return e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon; }
    /** NeoForge's {@code HolderLookup.Provider.holder(ResourceKey)}. */
    public static <T> java.util.Optional<net.minecraft.core.Holder.Reference<T>> holder(net.minecraft.core.HolderLookup.Provider p, net.minecraft.resources.ResourceKey<T> key) {
        @SuppressWarnings({"unchecked", "rawtypes"}) net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> reg = (net.minecraft.resources.ResourceKey) net.minecraft.resources.ResourceKey.createRegistryKey(key.registry());
        return p.lookup(reg).flatMap(l -> l.get(key));
    }
    public static <T> net.minecraft.core.Holder.Reference<T> holderOrThrow(net.minecraft.core.HolderLookup.Provider p, net.minecraft.resources.ResourceKey<T> key) {
        return holder(p, key).orElseThrow(() -> new IllegalStateException("Missing element " + key));
    }

    /** NeoForge DyeColor.getTag(): the c:dyes/<color> item tag. */
    public static net.minecraft.tags.TagKey<net.minecraft.world.item.Item> dyeTag(net.minecraft.world.item.DyeColor c) {
        return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "dyes/" + c.getName()));
    }
    /** NeoForge DyeColor.getDyedTag(): the c:dyed/<color> item tag. */
    public static net.minecraft.tags.TagKey<net.minecraft.world.item.Item> dyedTag(net.minecraft.world.item.DyeColor c) {
        return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "dyed/" + c.getName()));
    }

    /** NeoForge Rarity.getStyleModifier(): colours a style with the rarity colour. */
    public static java.util.function.UnaryOperator<net.minecraft.network.chat.Style> rarityStyle(net.minecraft.world.item.Rarity r) { return st -> st.withColor(r.color()); }
    /** NeoForge DataComponentInput.getOrDefault(Supplier, T); the interface is protected, hence reflection. */
    public static Object inputGetOrDefault(Object in, java.util.function.Supplier<?> t, Object d) {
        try {
            if (INPUT_GET == null) { java.lang.reflect.Method m = Class.forName("net.minecraft.world.level.block.entity.BlockEntity$DataComponentInput").getMethod("getOrDefault", net.minecraft.core.component.DataComponentType.class, Object.class); m.setAccessible(true); INPUT_GET = m; }
            return INPUT_GET.invoke(in, t.get(), d);
        } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }
    private static java.lang.reflect.Method INPUT_GET;
    public static void removeFromBlockToItemMap(net.minecraft.world.item.BlockItem bi, java.util.Map<net.minecraft.world.level.block.Block, net.minecraft.world.item.Item> map, net.minecraft.world.item.Item item) { map.remove(bi.getBlock()); }

    /** A block's own NeoForge IBlockExtension override, by name and parameter types (cached per class). */
    private static java.lang.reflect.Method ownBlockMethod(Class<?> c, String name, Class<?>... params) {
        return OWN_BLOCK.computeIfAbsent(c.getName() + "#" + name, k -> {
            for (Class<?> x = c; x != null && x != net.minecraft.world.level.block.Block.class; x = x.getSuperclass())
                try { java.lang.reflect.Method m = x.getDeclaredMethod(name, params); m.setAccessible(true); return java.util.Optional.of(m); } catch (NoSuchMethodException ignored) {}
            return java.util.Optional.empty();
        }).orElse(null);
    }
    private static final java.util.Map<String, java.util.Optional<java.lang.reflect.Method>> OWN_BLOCK = new java.util.concurrent.ConcurrentHashMap<>();
    private static Object callOwn(java.lang.reflect.Method m, Object recv, Object... args) {
        try { return m.invoke(recv, args); } catch (java.lang.reflect.InvocationTargetException e) { if (e.getCause() instanceof RuntimeException r) throw r; throw new RuntimeException(e.getCause()); } catch (IllegalAccessException e) { throw new RuntimeException(e); }
    }
    /** NeoForge BlockState.isFertile: the block's override, else moist vanilla farmland. */
    public static boolean isFertile(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.BlockGetter g, net.minecraft.core.BlockPos p) {
        java.lang.reflect.Method m = ownBlockMethod(s.getBlock().getClass(), "isFertile", net.minecraft.world.level.block.state.BlockState.class, net.minecraft.world.level.BlockGetter.class, net.minecraft.core.BlockPos.class);
        if (m != null) return (Boolean) callOwn(m, s.getBlock(), s, g, p);
        return s.is(net.minecraft.world.level.block.Blocks.FARMLAND) && s.getValue(net.minecraft.world.level.block.FarmBlock.MOISTURE) > 0;
    }
    /** NeoForge BlockState.canSustainPlant: the soil block's override, else DEFAULT (the plant's vanilla mayPlaceOn decides). */ // not26x
    public static net.neoforged.neoforge.common.util.TriState canSustainPlant(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.BlockGetter g, net.minecraft.core.BlockPos p, net.minecraft.core.Direction d, net.minecraft.world.level.block.state.BlockState plant) { // not26x
        java.lang.reflect.Method m = ownBlockMethod(s.getBlock().getClass(), "canSustainPlant", net.minecraft.world.level.block.state.BlockState.class, net.minecraft.world.level.BlockGetter.class, net.minecraft.core.BlockPos.class, net.minecraft.core.Direction.class, net.minecraft.world.level.block.state.BlockState.class); // not26x
        if (m != null) return (net.neoforged.neoforge.common.util.TriState) callOwn(m, s.getBlock(), s, g, p, d, plant); // not26x
        return net.neoforged.neoforge.common.util.TriState.DEFAULT; // not26x
    } // not26x
    /** NeoForge BlockState.canBeHydrated: the block's override, else any water. */
    public static boolean canBeHydrated(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.BlockGetter g, net.minecraft.core.BlockPos p, net.minecraft.world.level.material.FluidState f, net.minecraft.core.BlockPos fp) {
        java.lang.reflect.Method m = ownBlockMethod(s.getBlock().getClass(), "canBeHydrated", net.minecraft.world.level.block.state.BlockState.class, net.minecraft.world.level.BlockGetter.class, net.minecraft.core.BlockPos.class, net.minecraft.world.level.material.FluidState.class, net.minecraft.core.BlockPos.class);
        if (m != null) return (Boolean) callOwn(m, s.getBlock(), s, g, p, f, fp);
        return f.is(net.minecraft.tags.FluidTags.WATER);
    }
    /** NeoForge ComposterBlock.getValue: the compost chance, or -1 when the item does not compost. */ // not26x
    public static float compostValue(net.minecraft.world.item.ItemStack s) { // not26x
        net.minecraft.world.item.Item i = s.getItem(); // not26x
        return net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.containsKey(i) ? net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.getFloat(i) : -1f; // not26x
    } // not26x
    /** NeoForge PotionBrewing.getRecipes: custom IBrewingRecipes. Keystone has no brewing-recipe registry yet, so none. */ // not26x
    public static java.util.List<Object> brewingRecipes(net.minecraft.world.item.alchemy.PotionBrewing b) { return java.util.List.of(); } // not26x
    @SuppressWarnings("unchecked") private static <T> net.minecraft.core.component.DataComponentType<T> dc(java.util.function.Supplier<?> s) { return (net.minecraft.core.component.DataComponentType<T>) s.get(); }
    // NeoForge IDataComponentMapBuilderExtensions: DataComponentMap.Builder.set(Supplier<DataComponentType>, value)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static net.minecraft.core.component.DataComponentMap.Builder builderSet(net.minecraft.core.component.DataComponentMap.Builder b, java.util.function.Supplier<?> t, Object v) { return b.set((net.minecraft.core.component.DataComponentType) dc(t), v); }
    // NeoForge IDataComponentHolderExtension on the DataComponentHolder interface (any implementor, not only ItemStack)
    public static Object holderGet(net.minecraft.core.component.DataComponentHolder h, java.util.function.Supplier<?> t) { return h.get(dc(t)); }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Object holderGetOrDefault(net.minecraft.core.component.DataComponentHolder h, java.util.function.Supplier<?> t, Object d) { return h.getOrDefault((net.minecraft.core.component.DataComponentType) dc(t), d); }
    public static boolean holderHas(net.minecraft.core.component.DataComponentHolder h, java.util.function.Supplier<?> t) { return h.has(dc(t)); }
    @SuppressWarnings({"unchecked", "rawtypes"}) // not26x
    public static void holderAddToTooltip(net.minecraft.core.component.DataComponentHolder h, java.util.function.Supplier<?> t, net.minecraft.world.item.Item.TooltipContext ctx, java.util.function.Consumer<net.minecraft.network.chat.Component> adder, net.minecraft.world.item.TooltipFlag flag) { // not26x
        Object v = h.get(dc(t)); // not26x
        if (v instanceof net.minecraft.world.item.component.TooltipProvider p) p.addToTooltip(ctx, adder, flag); // not26x
    } // not26x
    // NeoForge BlockEntity.DataComponentInput.get(Supplier) (getOrDefault is inputGetOrDefault)
    public static Object inputGet(Object in, java.util.function.Supplier<?> t) {
        try {
            java.lang.reflect.Method m = Class.forName("net.minecraft.world.level.block.entity.BlockEntity$DataComponentInput").getMethod("get", net.minecraft.core.component.DataComponentType.class);
            m.setAccessible(true);
            return m.invoke(in, t.get());
        } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }
    public static Object dcGet(net.minecraft.world.item.ItemStack st, java.util.function.Supplier<?> t) { return st.get(dc(t)); }
    public static Object dcGetOrDefault(net.minecraft.world.item.ItemStack st, java.util.function.Supplier<?> t, Object d) { return st.getOrDefault(dc(t), d); }
    public static boolean dcHas(net.minecraft.world.item.ItemStack st, java.util.function.Supplier<?> t) { return st.has(dc(t)); }
    public static Object dcSet(net.minecraft.world.item.ItemStack st, java.util.function.Supplier<?> t, Object v) { return st.set(dc(t), v); }
    public static Object dcRemove(net.minecraft.world.item.ItemStack st, java.util.function.Supplier<?> t) { return st.remove(dc(t)); }
}
