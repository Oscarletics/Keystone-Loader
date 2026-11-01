package net.neoforged.neoforge.registries;

import java.util.*;
import java.util.function.*;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;

/** Collects registrations and performs them when Keystone finishes constructing NeoForge mods. */
public class DeferredRegister<T> {
    private static final List<DeferredRegister<?>> PENDING = new ArrayList<>();
    protected final ResourceKey<? extends Registry<T>> registryKey;
    protected final String namespace;
    private final Map<DeferredHolder<T, ? extends T>, Supplier<? extends T>> entries = new LinkedHashMap<>();
    private boolean registered, seenBus;

    protected DeferredRegister(ResourceKey<? extends Registry<T>> key, String ns) { registryKey = key; namespace = ns; }
    public static <T> DeferredRegister<T> create(Registry<T> reg, String ns) { return new DeferredRegister<>(reg.key(), ns); }
    public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> key, String ns) { return new DeferredRegister<>(key, ns); }
    public static <B> DeferredRegister<B> create(ResourceLocation registry, String ns) { return new DeferredRegister<>(ResourceKey.createRegistryKey(registry), ns); }
    public static Items createItems(String ns) { return new Items(ns); }
    public static Blocks createBlocks(String ns) { return new Blocks(ns); }
    public static DataComponents createDataComponents(String ns) { return new DataComponents(Registries.DATA_COMPONENT_TYPE, ns); }
    public static DataComponents createDataComponents(ResourceKey<Registry<DataComponentType<?>>> key, String ns) { return new DataComponents(key, ns); }

    public <I extends T> DeferredHolder<T, I> register(String name, Supplier<? extends I> sup) { return register(name, id -> sup.get()); }
    public <I extends T> DeferredHolder<T, I> register(String name, Function<ResourceLocation, ? extends I> fn) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(namespace, name);
        DeferredHolder<T, I> h = createHolder(registryKey, id);
        add(h, () -> fn.apply(id));
        return h;
    }
    protected <I extends T> void add(DeferredHolder<T, I> h, Supplier<? extends I> sup) {
        if (registered) throw new IllegalStateException("Cannot register " + h.getId() + " after its DeferredRegister was registered");
        if (entries.putIfAbsent(h, sup) != null) throw new IllegalArgumentException("Duplicate registration " + h.getId());
    }
    protected <I extends T> DeferredHolder<T, I> createHolder(ResourceKey<? extends Registry<T>> reg, ResourceLocation id) { return DeferredHolder.create(ResourceKey.create(reg, id)); }

    public void register(IEventBus bus) {
        if (seenBus) throw new IllegalStateException("DeferredRegister for " + registryKey.location() + " registered twice");
        seenBus = true;
        synchronized (PENDING) { PENDING.add(this); }
    }

    public Collection<DeferredHolder<T, ? extends T>> getEntries() { return Collections.unmodifiableSet(entries.keySet()); }
    public ResourceKey<? extends Registry<T>> getRegistryKey() { return registryKey; }
    public ResourceLocation getRegistryName() { return registryKey.location(); }
    public String getNamespace() { return namespace; }
    @SuppressWarnings("unchecked") public Registry<T> getRegistry() { return (Registry<T>) BuiltInRegistries.REGISTRY.get(registryKey.location()); }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void doRegister() {
        registered = true;
        Registry<T> reg = getRegistry();
        if (reg == null) { dev.keystone.loader.KeystoneLoader.logError("DeferredRegister: registry " + registryKey.location() + " (" + namespace + ") is not a built-in registry; Keystone only supports built-in registries"); return; }
        for (Map.Entry<DeferredHolder<T, ? extends T>, Supplier<? extends T>> e : entries.entrySet()) Registry.register((Registry) reg, e.getKey().getId(), e.getValue().get());
    }

    /** Called by Keystone: registers every pending DeferredRegister, built-in registry order first (blocks before items). */
    public static void keystone$registerAll() {
        List<DeferredRegister<?>> list;
        synchronized (PENDING) { list = new ArrayList<>(PENDING); PENDING.clear(); }
        List<String> first = Arrays.asList("minecraft:block", "minecraft:fluid", "minecraft:item");
        list.sort(Comparator.comparingInt(d -> { int i = first.indexOf(d.registryKey.location().toString()); return i < 0 ? first.size() : i; }));
        for (DeferredRegister<?> d : list) d.doRegister();
    }

    public static class Items extends DeferredRegister<Item> {
        protected Items(String ns) { super(Registries.ITEM, ns); }
        @Override public <I extends Item> DeferredItem<I> register(String name, Supplier<? extends I> sup) { return (DeferredItem<I>) super.register(name, sup); }
        @Override public <I extends Item> DeferredItem<I> register(String name, Function<ResourceLocation, ? extends I> fn) { return (DeferredItem<I>) super.register(name, fn); }
        @Override protected <I extends Item> DeferredHolder<Item, I> createHolder(ResourceKey<? extends Registry<Item>> reg, ResourceLocation id) { return DeferredItem.createItem(ResourceKey.create(reg, id)); }
        public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> fn, Item.Properties props) { return register(name, () -> fn.apply(props)); }
        public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> fn) { return registerItem(name, fn, new Item.Properties()); }
        public DeferredItem<Item> registerSimpleItem(String name, Item.Properties props) { return registerItem(name, Item::new, props); }
        public DeferredItem<Item> registerSimpleItem(String name) { return registerItem(name, Item::new, new Item.Properties()); }
        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block, Item.Properties props) { return register(name, () -> new BlockItem(block.get(), props)); }
        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block) { return registerSimpleBlockItem(name, block, new Item.Properties()); }
        public DeferredItem<BlockItem> registerSimpleBlockItem(DeferredHolder<Block, ?> block, Item.Properties props) { return registerSimpleBlockItem(block.getId().getPath(), block, props); }
        public DeferredItem<BlockItem> registerSimpleBlockItem(DeferredHolder<Block, ?> block) { return registerSimpleBlockItem(block, new Item.Properties()); }
    }

    public static class Blocks extends DeferredRegister<Block> {
        protected Blocks(String ns) { super(Registries.BLOCK, ns); }
        @Override public <B extends Block> DeferredBlock<B> register(String name, Supplier<? extends B> sup) { return (DeferredBlock<B>) super.register(name, sup); }
        @Override public <B extends Block> DeferredBlock<B> register(String name, Function<ResourceLocation, ? extends B> fn) { return (DeferredBlock<B>) super.register(name, fn); }
        @Override protected <B extends Block> DeferredHolder<Block, B> createHolder(ResourceKey<? extends Registry<Block>> reg, ResourceLocation id) { return DeferredBlock.createBlock(ResourceKey.create(reg, id)); }
        public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> fn, BlockBehaviour.Properties props) { return register(name, () -> fn.apply(props)); }
        public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> fn) { return registerBlock(name, fn, BlockBehaviour.Properties.of()); }
        public DeferredBlock<Block> registerSimpleBlock(String name, BlockBehaviour.Properties props) { return registerBlock(name, Block::new, props); }
        public DeferredBlock<Block> registerSimpleBlock(String name) { return registerSimpleBlock(name, BlockBehaviour.Properties.of()); }
    }

    public static class DataComponents extends DeferredRegister<DataComponentType<?>> {
        protected DataComponents(ResourceKey<? extends Registry<DataComponentType<?>>> key, String ns) { super(key, ns); }
        public <D> DeferredHolder<DataComponentType<?>, DataComponentType<D>> registerComponentType(String name, UnaryOperator<DataComponentType.Builder<D>> b) { return register(name, () -> b.apply(DataComponentType.builder()).build()); }
    }
}
