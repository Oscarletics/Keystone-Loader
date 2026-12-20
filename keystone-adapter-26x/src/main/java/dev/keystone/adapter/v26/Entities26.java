package dev.keystone.adapter.v26;

import dev.keystone.api.Identifier;
import dev.keystone.api.Side;
import dev.keystone.api.entity.EntityAttributes;
import dev.keystone.api.entity.EntityCategory;
import dev.keystone.api.entity.EntityDefinition;
import dev.keystone.api.entity.EntityType;
import dev.keystone.api.item.CreativeTabs;
import dev.keystone.api.world.World;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.UniformInt;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Deferred entity types, spawn eggs, attributes, spawn placement and natural spawns on 26.x. */
public final class Entities26 {
    private Entities26() {}

    static final Runtime26.Deferred<EntityDefinition, EntityType, net.minecraft.world.entity.EntityType<?>> ENTITIES =
            new Runtime26.Deferred<>(Identifier.of("minecraft", "entity_type"), BuiltInRegistries.ENTITY_TYPE, Entities26::wrapUnknown);

    public static final Map<net.minecraft.world.entity.EntityType<? extends LivingEntity>, AttributeSupplier> ATTRIBUTES = new ConcurrentHashMap<>();
    private static final Map<net.minecraft.world.entity.EntityType<? extends LivingEntity>, EntityDefinition> ATTRIBUTE_DEFS = new ConcurrentHashMap<>();
    static final List<NaturalRule> NATURAL = new ArrayList<>();
    public static final Map<Identifier, EntityDefinition> DEFINITIONS = new ConcurrentHashMap<>();

    record NaturalRule(net.minecraft.world.entity.EntityType<?> type, MobCategory category, int weight, int min, int max, java.util.List<Identifier> biomes) {}
    record TypeW(net.minecraft.world.entity.EntityType<?> mc, Identifier id) implements EntityType {
        @Override public Identifier id() { return id; }
    }

    static EntityType wrapUnknown(net.minecraft.world.entity.EntityType<?> t) {
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(t);
        return new TypeW(t, key == null ? Identifier.of("minecraft", "unknown") : Wrappers.id(key));
    }

    static Runtime26.Deferred<EntityDefinition, EntityType, net.minecraft.world.entity.EntityType<?>> entities() { return ENTITIES; }

    static void bindAll() {
        for (var e : ENTITIES.pending.entrySet()) {
            Identifier id = e.getKey();
            EntityDefinition d = e.getValue();
            DEFINITIONS.put(id, d);
            ResourceKey<net.minecraft.world.entity.EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Wrappers.mc(id));
            MobCategory cat = category(d.category());
            net.minecraft.world.entity.EntityType<?> type;
            if (d.kind() == EntityDefinition.Kind.PROJECTILE) {
                var builder = net.minecraft.world.entity.EntityType.Builder.<KeystoneProjectile>of(
                        (t, level) -> new KeystoneProjectile((net.minecraft.world.entity.EntityType<KeystoneProjectile>) t, level, d, id), cat)
                        .sized(d.width(), d.height())
                        .clientTrackingRange(4)
                        .updateInterval(10);
                if (d.fireImmune()) builder.fireImmune();
                type = builder.build(key);
            } else {
                var builder = net.minecraft.world.entity.EntityType.Builder.<KeystoneMob>of(
                        (t, level) -> new KeystoneMob((net.minecraft.world.entity.EntityType<KeystoneMob>) t, level, d, id), cat)
                        .sized(d.width(), d.height())
                        .clientTrackingRange(8);
                if (d.fireImmune()) builder.fireImmune();
                type = builder.build(key);
                ATTRIBUTE_DEFS.put((net.minecraft.world.entity.EntityType<? extends LivingEntity>) type, d);
            }
            net.minecraft.core.Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
            ENTITIES.bound.put(id, new TypeW(type, id));
            if (d.hasSpawnEgg()) registerEgg(id, type);
            if (d.kind() == EntityDefinition.Kind.MOB) registerPlacement(type);
            if (d.naturalWeight() > 0) NATURAL.add(new NaturalRule(type, cat, d.naturalWeight(), d.naturalMin(), d.naturalMax(), List.copyOf(d.naturalBiomes())));
        }
    }

    /** 26.4 renamed {@code Item.Properties.spawnEgg} to {@code spawns}. */
    private static Item.Properties applySpawnEgg(Item.Properties p, net.minecraft.world.entity.EntityType<?> type) {
        try {
            java.lang.reflect.Method m;
            try { m = Item.Properties.class.getMethod("spawns", net.minecraft.world.entity.EntityType.class); }
            catch (NoSuchMethodException e) { m = Item.Properties.class.getMethod("spawnEgg", net.minecraft.world.entity.EntityType.class); }
            return (Item.Properties) m.invoke(p, type);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not configure spawn egg for " + type, e);
        }
    }

    private static void registerEgg(Identifier entityId, net.minecraft.world.entity.EntityType<?> type) {
        Identifier eggId = Identifier.of(entityId.namespace(), entityId.path() + "_spawn_egg");
        ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, Wrappers.mc(eggId));
        Item.Properties p = applySpawnEgg(new Item.Properties().setId(ik), type);
        Item egg = new SpawnEggItem(p);
        net.minecraft.core.Registry.register(BuiltInRegistries.ITEM, ik, egg);
        Runtime26.ITEMS.bound.put(eggId, new Wrappers.ItemW(egg));
        Runtime26.TAB_ADDITIONS.computeIfAbsent(Runtime26.vanillaTab(CreativeTabs.MISC), k -> new ArrayList<>()).add(egg);
    }

    private static void registerPlacement(net.minecraft.world.entity.EntityType<?> type) {
        try {
            var m = net.minecraft.world.entity.SpawnPlacements.class.getDeclaredMethod("register",
                    net.minecraft.world.entity.EntityType.class,
                    net.minecraft.world.entity.SpawnPlacementType.class,
                    net.minecraft.world.level.levelgen.Heightmap.Types.class,
                    net.minecraft.world.entity.SpawnPlacements.SpawnPredicate.class);
            m.setAccessible(true);
            m.invoke(null, type, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (net.minecraft.world.entity.SpawnPlacements.SpawnPredicate<KeystoneMob>)
                            (et, level, reason, pos, random) -> net.minecraft.world.entity.Mob.checkMobSpawnRules(et, level, reason, pos, random));
        } catch (Throwable t) {
            KeystoneLoader.log("WARN could not register spawn placement for " + type + ": " + t);
        }
    }

    public static boolean hasSupplier(net.minecraft.world.entity.EntityType<?> type) {
        return ATTRIBUTE_DEFS.containsKey(type) || ATTRIBUTES.containsKey(type);
    }

    public static AttributeSupplier supplier(net.minecraft.world.entity.EntityType<? extends LivingEntity> type) {
        AttributeSupplier s = ATTRIBUTES.get(type);
        if (s != null) return s;
        EntityDefinition d = ATTRIBUTE_DEFS.get(type);
        return d == null ? null : ATTRIBUTES.computeIfAbsent(type, k -> attributesOf(d));
    }

    static AttributeSupplier attributesOf(EntityDefinition d) {
        AttributeSupplier.Builder b = net.minecraft.world.entity.Mob.createMobAttributes();
        EntityAttributes a = d.attributes();
        if (a != null) {
            if (a.health() != null) b.add(Attributes.MAX_HEALTH, a.health());
            if (a.movementSpeed() != null) b.add(Attributes.MOVEMENT_SPEED, a.movementSpeed());
            if (a.followRange() != null) b.add(Attributes.FOLLOW_RANGE, a.followRange());
            if (a.attackDamage() != null) b.add(Attributes.ATTACK_DAMAGE, a.attackDamage());
            if (a.armor() != null) b.add(Attributes.ARMOR, a.armor());
        }
        return b.build();
    }

    static MobCategory category(EntityCategory c) {
        return switch (c) {
            case MONSTER -> MobCategory.MONSTER;
            case AMBIENT -> MobCategory.AMBIENT;
            case WATER_AMBIENT -> MobCategory.WATER_AMBIENT;
            case WATER_CREATURE -> MobCategory.WATER_CREATURE;
            case MISC -> MobCategory.MISC;
            default -> MobCategory.CREATURE;
        };
    }


    /** 26.3 is (type, IntProvider); 26.1–26.2 is (type, min, max). */
    static MobSpawnSettings.SpawnerData spawnerData(net.minecraft.world.entity.EntityType<?> type, int min, int max) {
        try {
            try {
                return MobSpawnSettings.SpawnerData.class
                        .getConstructor(net.minecraft.world.entity.EntityType.class, net.minecraft.util.valueproviders.IntProvider.class)
                        .newInstance(type, UniformInt.of(min, max));
            } catch (NoSuchMethodException e) {
                return (MobSpawnSettings.SpawnerData) MobSpawnSettings.SpawnerData.class
                        .getConstructor(net.minecraft.world.entity.EntityType.class, int.class, int.class)
                        .newInstance(type, min, max);
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    /** Biome currently being filled by {@code NaturalSpawner}; {@code null} outside a spawn pass. */
    public static final ThreadLocal<Identifier> CURRENT_BIOME = new ThreadLocal<>();

    /** Appends Keystone natural-spawn entries for the given category, filtered by {@link #CURRENT_BIOME}. */
    public static WeightedList<MobSpawnSettings.SpawnerData> withNatural(WeightedList<MobSpawnSettings.SpawnerData> current, MobCategory category) {
        return withNatural(current, category, CURRENT_BIOME.get());
    }

    /**
     * Appends Keystone natural-spawn entries for the given category and biome.
     * A biome-restricted rule is skipped when {@code biome} is {@code null}.
     */
    public static WeightedList<MobSpawnSettings.SpawnerData> withNatural(WeightedList<MobSpawnSettings.SpawnerData> current, MobCategory category, Identifier biome) {
        List<dev.keystone.api.worldgen.BiomeModification> biomeMods = biome == null ? null : Biomes26.SPAWNS.get(biome);
        if (NATURAL.isEmpty() && biomeMods == null) return current;
        List<Weighted<MobSpawnSettings.SpawnerData>> list = new ArrayList<>(current.unwrap());
        boolean added = false;
        if (biomeMods != null) for (dev.keystone.api.worldgen.BiomeModification m : biomeMods) {
            if (m.category() != null && category(m.category()) != category) continue;
            var t = BuiltInRegistries.ENTITY_TYPE.getOptional(Wrappers.mc(m.target()));
            if (t.isEmpty()) continue;
            if (m.kind() == dev.keystone.api.worldgen.BiomeModification.Kind.ADD_SPAWN) {
                if (m.category() == null) continue;
                list.add(new Weighted<>(spawnerData(t.get(), m.min(), m.max()), m.weight()));
                added = true;
            } else if (list.removeIf(w -> w.value().type() == t.get())) added = true;
        }
        for (NaturalRule rule : NATURAL) {
            if (rule.category != category) continue;
            if (!rule.biomes.isEmpty()) {
                if (biome == null || !rule.biomes.contains(biome)) continue;
            }
            MobSpawnSettings.SpawnerData data = spawnerData(rule.type, rule.min, rule.max);
            list.add(new Weighted<>(data, rule.weight));
            added = true;
        }
        return added ? WeightedList.of(list) : current;
    }

    public static Identifier biomeId(net.minecraft.core.Holder<?> holder) {
        if (holder == null) return null;
        return holder.unwrapKey().map(k -> Wrappers.id(k.identifier())).orElse(null);
    }

    public static Identifier biomeId(net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos) {
        try { return biomeId(level.getBiome(pos)); }
        catch (Throwable t) { return null; }
    }

    public static void postSpawn(ServerLevel level, net.minecraft.world.entity.Entity e) {
        dev.keystone.api.entity.Entity wrapped = wrap(e);
        Hooks.EVENTS.post(dev.keystone.api.event.EntityEvents.SPAWN, new dev.keystone.api.event.EntityEvents.Spawn() {
            @Override public World world() { return new Wrappers.WorldW(level); }
            @Override public dev.keystone.api.entity.Entity entity() { return wrapped; }
        });
    }

    static dev.keystone.api.entity.Entity wrap(net.minecraft.world.entity.Entity e) {
        if (e instanceof net.minecraft.server.level.ServerPlayer sp) return new Wrappers.PlayerW(sp);
        if (e instanceof LivingEntity living) return new Wrappers.LivingW(living);
        return new EntityW(e);
    }

    static dev.keystone.api.entity.Entity spawnEntity(World world, Identifier type, double x, double y, double z) {
        if (!(world instanceof Wrappers.WorldW ww)) return null;
        ServerLevel level = ww.mc();
        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(Wrappers.mc(type))) return null;
        var vanilla = BuiltInRegistries.ENTITY_TYPE.getValue(Wrappers.mc(type));
        net.minecraft.world.entity.Entity e = vanilla.create(level, EntitySpawnReason.COMMAND);
        if (e == null) return null;
        e.snapTo(x, y, z, 0, 0);
        if (!level.addFreshEntity(e)) return null;
        return wrap(e);
    }

    static dev.keystone.api.entity.Entity shootEntity(dev.keystone.api.entity.Player player, Identifier type, double speed) {
        if (player == null || !(player.world() instanceof Wrappers.WorldW ww)) return null;
        ServerLevel level = ww.mc();
        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(Wrappers.mc(type))) return null;
        var vanilla = BuiltInRegistries.ENTITY_TYPE.getValue(Wrappers.mc(type));
        net.minecraft.world.entity.Entity e = vanilla.create(level, EntitySpawnReason.COMMAND);
        if (e == null) return null;
        net.minecraft.world.entity.player.Player mcPlayer = player instanceof Wrappers.PlayerW pw ? pw.mc() : null;
        double yaw = player.yaw();
        double pitch = player.pitch();
        double eyeY = mcPlayer != null ? mcPlayer.getEyeY() : player.y() + 1.6;
        double pr = Math.toRadians(pitch);
        double yr = Math.toRadians(yaw);
        double lx = -Math.cos(pr) * Math.sin(yr);
        double ly = -Math.sin(pr);
        double lz = Math.cos(pr) * Math.cos(yr);
        if (mcPlayer != null) {
            var look = mcPlayer.getLookAngle();
            lx = look.x; ly = look.y; lz = look.z;
            yaw = mcPlayer.getYRot();
            pitch = mcPlayer.getXRot();
        }
        double x = player.x() + lx * 0.5;
        double y = eyeY + ly * 0.5;
        double z = player.z() + lz * 0.5;
        e.snapTo(x, y, z, (float) yaw, (float) pitch);
        if (e instanceof net.minecraft.world.entity.projectile.Projectile proj) {
            if (mcPlayer != null) proj.setOwner(mcPlayer);
            proj.shoot(lx, ly, lz, (float) speed, 1.0f);
        } else {
            e.setDeltaMovement(lx * speed, ly * speed, lz * speed);
        }
        if (!level.addFreshEntity(e)) return null;
        return wrap(e);
    }

    record EntityW(net.minecraft.world.entity.Entity mc) implements dev.keystone.api.entity.Entity {
        public java.util.UUID uuid() { return mc.getUUID(); }
        public World world() { return mc.level() instanceof ServerLevel sl ? new Wrappers.WorldW(sl) : null; }
        public double x() { return mc.getX(); }
        public double y() { return mc.getY(); }
        public double z() { return mc.getZ(); }
        public Identifier typeId() {
            var k = BuiltInRegistries.ENTITY_TYPE.getKey(mc.getType());
            return k == null ? Identifier.of("minecraft", "unknown") : Wrappers.id(k);
        }
        public void discard() { mc.discard(); }
        public dev.keystone.api.block.PersistentData data() { return Wrappers.entityData(mc); }
        public float yaw() { return mc.getYRot(); }
        public float pitch() { return mc.getXRot(); }
        public void push(double x, double y, double z) { mc.push(x, y, z); }
    }
}
