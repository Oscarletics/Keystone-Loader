package net.neoforged.neoforge.registries;

import java.util.*;
import java.util.function.*;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;

/**
 * NeoForge 26.x DeferredRegister: collects registrations and performs them when Keystone finishes constructing NeoForge
 * mods. As in NeoForge 26.x, item and block properties get their registry id set before the factory runs (vanilla
 * requires it since 1.21.2).
 */
public class DeferredRegister<T> {
    private static final List<DeferredRegister<?>> PENDING = new ArrayList<>();
    protected final ResourceKey<? extends Registry<T>> registryKey;
    protected final String namespace;
    private final Map<DeferredHolder<T, ? extends T>, Supplier<? extends T>> entries = new LinkedHashMap<>();
    private boolean registered, seenBus;

    protected DeferredRegister(ResourceKey<? extends Registry<T>> key, String ns) { registryKey = key; namespace = ns; }
    public static <T> DeferredRegister<T> create(Registry<T> reg, String ns) { return new DeferredRegister<>(reg.key(), ns); }
    public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> key, String ns) { return new DeferredRegister<>(key, ns); }
    public static <B> DeferredRegister<B> create(Identifier registry, String ns) { return new DeferredRegister<>(ResourceKey.createRegistryKey(registry), ns); }
    public static Items createItems(String ns) { return new Items(ns); }
    public static Blocks createBlocks(String ns) { return new Blocks(ns); }
    public static DataComponents createDataComponents(ResourceKey<Registry<DataComponentType<?>>> key, String ns) { return new DataComponents(key, ns); }
    public static Entities createEntities(String ns) { return new Entities(ns); }

    public <I extends T> DeferredHolder<T, I> register(String name, Supplier<? extends I> sup) { return register(name, id -> sup.get()); }
    public <I extends T> DeferredHolder<T, I> register(String name, Function<Identifier, ? extends I> fn) {
        Identifier id = Identifier.fromNamespaceAndPath(namespace, name);
        DeferredHolder<T, I> h = createHolder(registryKey, id);
        if (registered) throw new IllegalStateException("Cannot register " + id + " after its DeferredRegister was registered");
        if (entries.putIfAbsent(h, () -> fn.apply(id)) != null) throw new IllegalArgumentException("Duplicate registration " + id);
        return h;
    }
    protected <I extends T> DeferredHolder<T, I> createHolder(ResourceKey<? extends Registry<T>> reg, Identifier id) { return DeferredHolder.create(ResourceKey.create(reg, id)); }

    public TagKey<T> createTagKey(String path) { return createTagKey(Identifier.fromNamespaceAndPath(namespace, path)); }
    public TagKey<T> createTagKey(Identifier id) { return TagKey.create(registryKey, id); }

    public void register(IEventBus bus) {
        if (seenBus) throw new IllegalStateException("DeferredRegister for " + registryKey.identifier() + " registered twice");
        seenBus = true;
        synchronized (PENDING) { PENDING.add(this); }
    }

    public Collection<DeferredHolder<T, ? extends T>> getEntries() { return Collections.unmodifiableSet(entries.keySet()); }
    public ResourceKey<? extends Registry<T>> getRegistryKey() { return registryKey; }
    public Identifier getRegistryName() { return registryKey.identifier(); }
    public String getNamespace() { return namespace; }
    /** Makes this register's registry (a mod-made, server-local registry) and returns it. */
    public Registry<T> makeRegistry(Consumer<RegistryBuilder<T>> configure) {
        RegistryBuilder<T> b = new RegistryBuilder<>(registryKey);
        configure.accept(b);
        return b.create();
    }
    public Supplier<Registry<T>> getRegistry() { return () -> dev.keystone.compat.neoforge.ModRegistries.get(registryKey); }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void doRegister() {
        registered = true;
        Registry<T> reg = dev.keystone.compat.neoforge.ModRegistries.get(registryKey);
        for (Map.Entry<DeferredHolder<T, ? extends T>, Supplier<? extends T>> e : entries.entrySet()) {
            T v = e.getValue().get();
            Holder.Reference h = Registry.registerForHolder((Registry) reg, e.getKey().getId(), v);
            // NeoForge binds at registration; vanilla only on freeze, but later entries often read earlier ones
            if (!h.isBound()) h.bindValue(v);
        }
    }

    /** Old ids resolve to the new entry on lookup (worlds, data packs, commands). */
    public void addAlias(Identifier from, Identifier to) {
        dev.keystone.compat.neoforge.RegistryAliases.add(registryKey, from, to);
    }

    /** Called by Keystone: registers every pending DeferredRegister, vanilla registry order first (blocks before items). */
    public static void keystone$registerAll() {
        List<DeferredRegister<?>> list;
        synchronized (PENDING) { list = new ArrayList<>(PENDING); PENDING.clear(); }
        // what blocks and items commonly read while being constructed (sounds, components, attributes, particles,
        // effects, fluid types/fluids) goes first, as NeoForge registers them earlier
        List<String> first = Arrays.asList("minecraft:sound_event", "minecraft:data_component_type", "minecraft:attribute", "minecraft:particle_type",
            "minecraft:mob_effect", "minecraft:potion", "neoforge:attachment_types", "neoforge:fluid_type", "minecraft:fluid", "minecraft:block", "minecraft:entity_type", "minecraft:item");
        list.sort(Comparator.comparingInt(d -> { int i = first.indexOf(d.registryKey.identifier().toString()); return i < 0 ? first.size() : i; }));
        Set<String> failed = new HashSet<>();
        for (DeferredRegister<?> d : list) {
            if (failed.contains(d.namespace)) continue;
            try { d.doRegister(); }
            catch (VirtualMachineError e) { throw e; }
            catch (Throwable e) {
                failed.add(d.namespace);
                if (Boolean.getBoolean("keystone.debug")) e.printStackTrace();
                dev.keystone.loader.KeystoneLoader.compatFailure(d.namespace, d.namespace, "", "register its " + d.registryKey.identifier() + " entries", e);
            }
        }
    }

    @SuppressWarnings("unchecked")
    public static class Items extends DeferredRegister<Item> {
        protected Items(String ns) { super(Registries.ITEM, ns); }
        @Override public <I extends Item> DeferredItem<I> register(String name, Function<Identifier, ? extends I> fn) { return (DeferredItem<I>) super.register(name, fn); }
        @Override public <I extends Item> DeferredItem<I> register(String name, Supplier<? extends I> sup) { return (DeferredItem<I>) super.register(name, sup); }
        @Override protected <I extends Item> DeferredItem<I> createHolder(ResourceKey<? extends Registry<Item>> reg, Identifier id) { return DeferredItem.createItem(ResourceKey.create(reg, id)); }
        private static Item.Properties withId(Item.Properties p, Identifier id) { return p.setId(ResourceKey.create(Registries.ITEM, id)); }
        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block, Supplier<Item.Properties> props) {
            return register(name, id -> new BlockItem(block.get(), withId(props.get(), id).useBlockDescriptionPrefix()));
        }
        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block, UnaryOperator<Item.Properties> props) { return registerSimpleBlockItem(name, block, () -> props.apply(new Item.Properties())); }
        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block) { return registerSimpleBlockItem(name, block, Item.Properties::new); }
        public DeferredItem<BlockItem> registerSimpleBlockItem(Holder<Block> block, Supplier<Item.Properties> props) { return registerSimpleBlockItem(block.unwrapKey().orElseThrow().identifier().getPath(), block::value, props); }
        public DeferredItem<BlockItem> registerSimpleBlockItem(Holder<Block> block, UnaryOperator<Item.Properties> props) { return registerSimpleBlockItem(block, () -> props.apply(new Item.Properties())); }
        public DeferredItem<BlockItem> registerSimpleBlockItem(Holder<Block> block) { return registerSimpleBlockItem(block, Item.Properties::new); }
        public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> fn, Supplier<Item.Properties> props) { return register(name, id -> fn.apply(withId(props.get(), id))); }
        public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> fn, UnaryOperator<Item.Properties> props) { return registerItem(name, fn, () -> props.apply(new Item.Properties())); }
        public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> fn) { return registerItem(name, fn, Item.Properties::new); }
        public DeferredItem<Item> registerSimpleItem(String name, Supplier<Item.Properties> props) { return registerItem(name, Item::new, props); }
        public DeferredItem<Item> registerSimpleItem(String name, UnaryOperator<Item.Properties> props) { return registerItem(name, Item::new, props); }
        public DeferredItem<Item> registerSimpleItem(String name) { return registerItem(name, Item::new); }
    }

    @SuppressWarnings("unchecked")
    public static class Blocks extends DeferredRegister<Block> {
        protected Blocks(String ns) { super(Registries.BLOCK, ns); }
        @Override public <B extends Block> DeferredBlock<B> register(String name, Function<Identifier, ? extends B> fn) { return (DeferredBlock<B>) super.register(name, fn); }
        @Override public <B extends Block> DeferredBlock<B> register(String name, Supplier<? extends B> sup) { return (DeferredBlock<B>) super.register(name, sup); }
        @Override protected <I extends Block> DeferredBlock<I> createHolder(ResourceKey<? extends Registry<Block>> reg, Identifier id) { return DeferredBlock.createBlock(ResourceKey.create(reg, id)); }
        public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> fn, Supplier<BlockBehaviour.Properties> props) {
            return register(name, id -> fn.apply(props.get().setId(ResourceKey.create(Registries.BLOCK, id))));
        }
        public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> fn, UnaryOperator<BlockBehaviour.Properties> props) { return registerBlock(name, fn, () -> props.apply(BlockBehaviour.Properties.of())); }
        public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> fn) { return registerBlock(name, fn, BlockBehaviour.Properties::of); }
        public DeferredBlock<Block> registerSimpleBlock(String name, Supplier<BlockBehaviour.Properties> props) { return registerBlock(name, Block::new, props); }
        public DeferredBlock<Block> registerSimpleBlock(String name, UnaryOperator<BlockBehaviour.Properties> props) { return registerBlock(name, Block::new, props); }
        public DeferredBlock<Block> registerSimpleBlock(String name) { return registerBlock(name, Block::new); }
    }

    public static class DataComponents extends DeferredRegister<DataComponentType<?>> {
        protected DataComponents(ResourceKey<Registry<DataComponentType<?>>> key, String ns) { super(key, ns); }
        public <D> DeferredHolder<DataComponentType<?>, DataComponentType<D>> registerComponentType(String name, UnaryOperator<DataComponentType.Builder<D>> b) { return register(name, () -> b.apply(DataComponentType.builder()).build()); }
    }

    public static class Entities extends DeferredRegister<EntityType<?>> {
        protected Entities(String ns) { super(Registries.ENTITY_TYPE, ns); }
        public <E extends Entity> DeferredHolder<EntityType<?>, EntityType<E>> registerEntityType(String name, EntityType.EntityFactory<E> f, MobCategory c) { return registerEntityType(name, f, c, UnaryOperator.identity()); }
        public <E extends Entity> DeferredHolder<EntityType<?>, EntityType<E>> registerEntityType(String name, EntityType.EntityFactory<E> f, MobCategory c, BiFunction<EntityType.EntityFactory<E>, MobCategory, EntityType.Builder<E>> b) {
            return register(name, id -> b.apply(f, c).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
        }
        public <E extends Entity> DeferredHolder<EntityType<?>, EntityType<E>> registerEntityType(String name, EntityType.EntityFactory<E> f, MobCategory c, UnaryOperator<EntityType.Builder<E>> op) {
            return registerEntityType(name, f, c, (ff, cc) -> op.apply(EntityType.Builder.of(ff, cc)));
        }
    }
}
