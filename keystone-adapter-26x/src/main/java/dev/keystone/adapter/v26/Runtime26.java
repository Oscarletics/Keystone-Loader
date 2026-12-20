package dev.keystone.adapter.v26;

import dev.keystone.api.Identifier;
import dev.keystone.api.block.Block;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.item.CreativeTabs;
import dev.keystone.api.item.Item;
import dev.keystone.api.item.ItemDefinition;
import dev.keystone.api.item.ItemStack;
import dev.keystone.api.particle.ParticleDefinition;
import dev.keystone.api.particle.ParticleType;
import dev.keystone.api.sound.SoundDefinition;
import dev.keystone.api.sound.SoundEvent;
import dev.keystone.api.world.BlockPos;
import dev.keystone.api.text.Text;
import dev.keystone.api.gui.SimpleScreen;
import dev.keystone.api.gui.MenuType;
import dev.keystone.api.gui.MenuDefinition;
import dev.keystone.api.effect.MobEffect;
import dev.keystone.api.effect.MobEffectDefinition;
import dev.keystone.api.entity.EntityDefinition;
import dev.keystone.api.entity.EntityType;
import dev.keystone.api.gui.HudOverlay;
import dev.keystone.api.entity.Player;
import dev.keystone.api.registry.Registry;
import dev.keystone.api.registry.RegistryRef;
import dev.keystone.api.spi.KeystoneRuntime;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.lang.reflect.Field;
import java.util.*;
import java.util.function.Function;

/**
 * 26.x runtime. Mods register during {@code BuiltInRegistries.freeze()} (see {@link Hooks}); the
 * definitions are then turned into real vanilla objects and registered before the freeze.
 */
public final class Runtime26 implements KeystoneRuntime {
    static String currentMod = "minecraft";

    /** Records definitions, then binds them to vanilla objects. */
    static final class Deferred<D, T, M> implements Registry<D, T> {
        final Identifier id; final net.minecraft.core.Registry<M> vanilla; final Function<M, T> wrap;
        final Map<Identifier, D> pending = new LinkedHashMap<>();
        final Map<Identifier, T> bound = new LinkedHashMap<>();
        Deferred(Identifier id, net.minecraft.core.Registry<M> vanilla, Function<M, T> wrap) { this.id = id; this.vanilla = vanilla; this.wrap = wrap; }
        @Override public Identifier id() { return id; }
        @Override public RegistryRef<T> register(String path, D def) {
            Identifier key = Identifier.of(currentMod, path);
            if (frozen) throw new IllegalStateException("Registries are frozen; register " + key + " during init");
            if (pending.putIfAbsent(key, Objects.requireNonNull(def)) != null) throw new IllegalArgumentException("Duplicate registration " + key);
            if (def instanceof ItemDefinition) dev.keystone.api.data.ItemTagging.register(key, (ItemDefinition) def);
            return new RegistryRef<T>() {
                public Identifier id() { return key; }
                public boolean isBound() { return bound.containsKey(key); }
                public T get() {
                    T t = bound.get(key);
                    if (t == null) throw new IllegalStateException(key + " is not bound yet (registries bind at the end of mod init)");
                    return t;
                }
                @Override public String toString() { return "RegistryRef[" + key + "]"; }
            };
        }
        @Override public Optional<T> get(Identifier i) {
            T t = bound.get(i);
            if (t != null) return Optional.of(t);
            return Optional.ofNullable(vanilla.getValue(Wrappers.mc(i))).map(wrap);
        }
    }

    static boolean frozen;
    static final Deferred<BlockDefinition, Block, net.minecraft.world.level.block.Block> BLOCKS =
            new Deferred<>(Identifier.of("minecraft", "block"), BuiltInRegistries.BLOCK, Wrappers.BlockW::new);
    static final Deferred<ItemDefinition, Item, net.minecraft.world.item.Item> ITEMS =
            new Deferred<>(Identifier.of("minecraft", "item"), BuiltInRegistries.ITEM, Wrappers.ItemW::new);
    /** Items to add to each vanilla creative tab. */
    static final Map<String, List<net.minecraft.world.item.Item>> TAB_ADDITIONS = new LinkedHashMap<>();

    @Override public Registry<BlockDefinition, Block> blocks() { return BLOCKS; }
    @Override public Registry<ItemDefinition, Item> items() { return ITEMS; }
    @Override public Registry<MenuDefinition, MenuType> menus() { return Menus26.registry(); }
    @Override public Registry<SoundDefinition, SoundEvent> sounds() { return Fx26.sounds(); }
    @Override public Registry<MobEffectDefinition, MobEffect> effects() { return Fx26.effects(); }
    @Override public Registry<ParticleDefinition, ParticleType> particles() { return Fx26.particles(); }
    @Override public Registry<EntityDefinition, EntityType> entities() { return Entities26.entities(); }
    @Override public dev.keystone.api.entity.Entity spawnEntity(dev.keystone.api.world.World world, Identifier type, double x, double y, double z) {
        return Entities26.spawnEntity(world, type, x, y, z);
    }
    @Override public dev.keystone.api.entity.Entity shootEntity(Player player, Identifier type, double speed) {
        return Entities26.shootEntity(player, type, speed);
    }
    @Override public ItemStack createStack(Item item, int count) {
        net.minecraft.world.item.Item mc = item instanceof Wrappers.ItemW w ? w.mc() : BuiltInRegistries.ITEM.getValue(Wrappers.mc(item.id()));
        return new Wrappers.StackW(new net.minecraft.world.item.ItemStack(mc, count));
    }
    @Override public void openMenu(Player player, MenuType type, Text title, BlockPos pos) { Menus26.openMenu(player, type, title, pos); }
    @Override public void openSimpleScreen(Player player, Identifier id, Text title) { Menus26.openSimpleScreen(player, id, title); }
    @Override public void openConfigScreen(Player player, String modId) {
        if (player instanceof Wrappers.PlayerW pw) Sync26.sendOpenConfig(pw.mc(), modId);
    }
    @Override public void registerSimpleScreen(Identifier id, java.util.function.Function<Text, SimpleScreen> factory) { Menus26.registerSimpleScreen(id, factory); }
    @Override public void registerHud(HudOverlay overlay) { Menus26.registerHud(overlay); }
    @Override public void openClientScreen(SimpleScreen screen) { Menus26.openClientScreen(screen); }
    @Override public void playSound(dev.keystone.api.world.World world, double x, double y, double z, Identifier sound, float volume, float pitch) { Fx26.playSound(world, x, y, z, sound, volume, pitch); }
    @Override public void playSound(Player player, Identifier sound, float volume, float pitch) { Fx26.playSound(player, sound, volume, pitch); }
    @Override public void spawnParticles(dev.keystone.api.world.World world, Identifier type, double x, double y, double z, int count, double vx, double vy, double vz, double speed) { Fx26.spawnParticles(world, type, x, y, z, count, vx, vy, vz, speed); }
    @Override public void registerKeyBinding(Identifier id, String defaultKey, String category, Runnable onPress) { Fx26.registerKeyBinding(id, defaultKey, category, onPress); }

    @Override public Registry<dev.keystone.api.enchantment.EnchantmentDefinition, dev.keystone.api.enchantment.Enchantment> enchantments() { return Enchant26.REGISTRY; }
    @Override public int enchantmentLevel(ItemStack stack, Identifier id) { return Enchant26.level(stack, id); }
    @Override public boolean canEnchant(ItemStack stack, Identifier id) { return Enchant26.canEnchant(stack, id); }
    @Override public boolean enchant(ItemStack stack, Identifier id, int level) { return Enchant26.enchant(stack, id, level); }
    @Override public Map<Identifier, Integer> enchantments(ItemStack stack) { return Enchant26.all(stack); }
    @Override public ItemStack enchantedBook(Identifier id, int level) { return Enchant26.book(id, level); }
    @Override public boolean grantAdvancement(Player player, Identifier id) { return Data26.grant(player, id); }
    @Override public boolean revokeAdvancement(Player player, Identifier id) { return Data26.revoke(player, id); }
    @Override public boolean hasAdvancement(Player player, Identifier id) { return Data26.has(player, id); }
    @Override public boolean isInTag(dev.keystone.api.data.TagType type, Identifier tag, Identifier entry) { return Data26.isInTag(type, tag, entry); }
    @Override public boolean placeFeature(dev.keystone.api.world.World world, Identifier feature, BlockPos pos) { return Data26.placeFeature(world, feature, pos); }
    @Override public Identifier biomeAt(dev.keystone.api.world.World world, BlockPos pos) { return Data26.biomeAt(world, pos); }
    @Override public void registerBlockEntityRenderer(Identifier block, dev.keystone.api.client.render.BlockEntityRenderer renderer) { RenderHooks26.BLOCK_ENTITY.put(block, renderer); }
    @Override public void registerEntityRenderHook(Identifier type, dev.keystone.api.client.render.EntityRenderHook hook) { RenderHooks26.entity(type, hook); }
    @Override public void registerItemProperty(Identifier id, dev.keystone.api.client.render.ItemProperty property) { RenderHooks26.ITEM_PROPERTIES.put(id, property); }
    @Override public void registerItemTint(Identifier item, dev.keystone.api.client.render.ItemTint tint) { RenderHooks26.ITEM_TINTS.put(item, tint); }
    @Override public void registerBlockTint(Identifier block, dev.keystone.api.client.render.BlockTint tint) { RenderHooks26.blockTint(block, tint); }
    @Override public void setBlockRenderLayer(Identifier block, dev.keystone.api.client.render.RenderLayer layer) { RenderHooks26.LAYERS.put(block, layer); }

    /** Keystone tab id to vanilla 26.x creative tab id. */
    static String vanillaTab(Identifier tab) {
        if (tab.equals(CreativeTabs.BUILDING)) return "minecraft:building_blocks";
        if (tab.equals(CreativeTabs.FOOD)) return "minecraft:food_and_drinks";
        if (tab.equals(CreativeTabs.TOOLS)) return "minecraft:tools_and_utilities";
        if (tab.equals(CreativeTabs.COMBAT)) return "minecraft:combat";
        if (tab.equals(CreativeTabs.MISC)) return "minecraft:ingredients";
        return tab.toString();
    }

    /** Applies the block sound for {@code m} across 26.1–26.3 ({@code SoundType}) and 26.4+ ({@code BlockSoundSets}). */
    static void applySound(BlockBehaviour.Properties p, BlockDefinition.Material m) {
        String field;
        switch (m) {
            case WOOD: field = "WOOD"; break;
            case GLASS: field = "GLASS"; break;
            case METAL: field = "METAL"; break;
            case PLANT: field = "GRASS"; break;
            case SOIL: field = "GRAVEL"; break;
            default: field = "STONE"; break;
        }
        try {
            Class<?> holder;
            Class<?> param;
            try {
                holder = Class.forName("net.minecraft.world.level.block.sounds.BlockSoundSets");
                param = ResourceKey.class;
            } catch (ClassNotFoundException e) {
                holder = Class.forName("net.minecraft.world.level.block.SoundType");
                param = holder;
            }
            Object val = holder.getField(field).get(null);
            BlockBehaviour.Properties.class.getMethod("sound", param).invoke(p, val);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not apply block sound " + field, e);
        }
    }

    /** Creates and registers vanilla objects for everything recorded. Called just before the freeze. */
    static void bindAll() {
        for (Map.Entry<Identifier, BlockDefinition> e : BLOCKS.pending.entrySet()) {
            BlockDefinition d = e.getValue();
            ResourceKey<net.minecraft.world.level.block.Block> key = ResourceKey.create(Registries.BLOCK, Wrappers.mc(e.getKey()));
            BlockBehaviour.Properties p = BlockBehaviour.Properties.of().setId(key)
                    .strength(d.hardness(), d.resistance());
            applySound(p, d.material());
            if (d.requiresTool()) p.requiresCorrectToolForDrops();
            if (d.material() == BlockDefinition.Material.GLASS) p.noOcclusion();
            java.util.Map<dev.keystone.api.block.StateProperty<?>, net.minecraft.world.level.block.state.properties.Property<?>> props = KeystoneBlock.prepareProps(d);
            KeystoneBlock.applyLight(p, d, props);
            KeystoneBlock kb = KeystoneBlock.create(p, d, e.getKey(), props);
            net.minecraft.world.level.block.Block b = net.minecraft.core.Registry.register(BuiltInRegistries.BLOCK, key, kb);
            if (d.blockEntity() != null) {
                class TypeHold { net.minecraft.world.level.block.entity.BlockEntityType<KeystoneBlockEntity> type; }
                TypeHold hold = new TypeHold();
                hold.type = createBlockEntityType(
                        (pos, st) -> new KeystoneBlockEntity(hold.type, pos, st, d.blockEntity(), e.getKey()),
                        kb);
                net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.entity.BlockEntityType<?>> bek =
                        net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE, Wrappers.mc(e.getKey()));
                net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE, bek, hold.type);
                kb.blockEntityType = hold.type;
            }
            for (net.minecraft.world.level.block.state.BlockState s : b.getStateDefinition().getPossibleStates()) {
                net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY.add(s);
                s.initCache();
            }
            Wrappers.DEFS.put(b, d);
            BLOCKS.bound.put(e.getKey(), new Wrappers.BlockW(b));
            if (d.withItem()) {
                ResourceKey<net.minecraft.world.item.Item> ik = ResourceKey.create(Registries.ITEM, Wrappers.mc(e.getKey()));
                BlockItem bi = new BlockItem(b, new net.minecraft.world.item.Item.Properties().setId(ik).useBlockDescriptionPrefix());
                bi.registerBlocks(net.minecraft.world.item.Item.BY_BLOCK, bi);
                net.minecraft.core.Registry.register(BuiltInRegistries.ITEM, ik, bi);
                ITEMS.bound.put(e.getKey(), new Wrappers.ItemW(bi));
                TAB_ADDITIONS.computeIfAbsent(vanillaTab(CreativeTabs.BUILDING), k -> new ArrayList<>()).add(bi);
            }
        }
        for (Map.Entry<Identifier, ItemDefinition> e : ITEMS.pending.entrySet()) {
            ItemDefinition d = e.getValue();
            ResourceKey<net.minecraft.world.item.Item> key = ResourceKey.create(Registries.ITEM, Wrappers.mc(e.getKey()));
            net.minecraft.world.item.Item.Properties p = new net.minecraft.world.item.Item.Properties().setId(key);
            if (d.toolType() == null && d.armorSlot() == null) {
                if (d.durability() > 0) p.durability(d.durability()); else p.stacksTo(d.maxStack());
            } else p.stacksTo(1);
            if (d.food() != null) p.food(new FoodProperties(d.food().nutrition(), d.food().saturation(), d.food().isAlwaysEdible()));
            net.minecraft.world.item.Item it = net.minecraft.core.Registry.register(BuiltInRegistries.ITEM, key, Equipment26.create(p, d));
            ITEMS.bound.put(e.getKey(), new Wrappers.ItemW(it));
            TAB_ADDITIONS.computeIfAbsent(vanillaTab(d.tab()), k -> new ArrayList<>()).add(it);
        }
        Menus26.bindAll();
        Fx26.bindAll();
        Entities26.bindAll();
        frozen = true;
    }

    /** Tab holders are only bound after the freeze, so this runs later (at server init). */
    private static boolean tabsBound;
    static synchronized void bindTabs() {
        if (tabsBound) return;
        tabsBound = true;
        for (Map.Entry<String, List<net.minecraft.world.item.Item>> e : TAB_ADDITIONS.entrySet()) addToTab(e.getKey(), e.getValue());
    }

    /** Wraps the tab's display generator so our items follow the vanilla ones. */
    private static void addToTab(String tabId, List<net.minecraft.world.item.Item> items) {
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(net.minecraft.resources.Identifier.parse(tabId));
        if (tab == null) { KeystoneLoader.log("WARN unknown creative tab " + tabId); return; }
        try {
            Field f = CreativeModeTab.class.getDeclaredField("displayItemsGenerator");
            f.setAccessible(true);
            CreativeModeTab.DisplayItemsGenerator orig = (CreativeModeTab.DisplayItemsGenerator) f.get(tab);
            // Output is a protected interface, so call it reflectively from a proxy.
            java.lang.reflect.Method accept = Class.forName("net.minecraft.world.item.CreativeModeTab$Output")
                    .getMethod("accept", net.minecraft.world.level.ItemLike.class);
            accept.setAccessible(true);
            Object wrapped = java.lang.reflect.Proxy.newProxyInstance(Runtime26.class.getClassLoader(),
                    new Class<?>[]{CreativeModeTab.DisplayItemsGenerator.class}, (proxy, m, args) -> {
                        if (!m.getName().equals("accept")) return m.invoke(orig, args);
                        m.setAccessible(true);
                        m.invoke(orig, args);
                        for (net.minecraft.world.item.Item i : items) accept.invoke(args[1], i);
                        return null;
                    });
            f.set(tab, wrapped);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            KeystoneLoader.log("WARN could not add items to creative tab " + tabId + ": " + ex);
        }
    }

    /**
     * 26.3 made {@code BlockEntityType}'s constructor and {@code BlockEntitySupplier} public;
     * 26.1 / 26.1.1 / 26.1.2 keep both package-private or the constructor private. Build via
     * reflection so the same adapter jar runs on every 26.x.
     */
    @SuppressWarnings("unchecked")
    static <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityType<T> createBlockEntityType(
            java.util.function.BiFunction<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, T> factory,
            net.minecraft.world.level.block.Block... valid) {
        try {
            Class<?> supplier = Class.forName("net.minecraft.world.level.block.entity.BlockEntityType$BlockEntitySupplier");
            Object proxy = java.lang.reflect.Proxy.newProxyInstance(supplier.getClassLoader(), new Class<?>[]{supplier}, (pxy, m, args) -> {
                if ("create".equals(m.getName()) && args != null && args.length == 2)
                    return factory.apply((net.minecraft.core.BlockPos) args[0], (net.minecraft.world.level.block.state.BlockState) args[1]);
                if ("equals".equals(m.getName())) return pxy == args[0];
                if ("hashCode".equals(m.getName())) return System.identityHashCode(pxy);
                if ("toString".equals(m.getName())) return "KeystoneBlockEntitySupplier";
                throw new UnsupportedOperationException(m.toString());
            });
            var ctor = net.minecraft.world.level.block.entity.BlockEntityType.class.getDeclaredConstructor(supplier, java.util.Set.class);
            ctor.setAccessible(true);
            return (net.minecraft.world.level.block.entity.BlockEntityType<T>) ctor.newInstance(proxy, java.util.Set.of(valid));
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Could not create a block entity type", e);
        }
    }

}
