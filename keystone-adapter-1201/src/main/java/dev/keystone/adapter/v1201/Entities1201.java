package dev.keystone.adapter.v1201;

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
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.MobSpawnSettings;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Deferred entity types, spawn eggs, attributes, spawn placement and natural spawns on 1.20.1. */
public final class Entities1201 {
    private Entities1201() {}

    static final Runtime1201.Deferred<EntityDefinition, EntityType, net.minecraft.world.entity.EntityType<?>> ENTITIES =
            new Runtime1201.Deferred<>(Identifier.of("minecraft", "entity_type"), BuiltInRegistries.ENTITY_TYPE, Entities1201::wrapUnknown);

    public static final Map<net.minecraft.world.entity.EntityType<? extends LivingEntity>, AttributeSupplier> ATTRIBUTES = new ConcurrentHashMap<>();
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

    static Runtime1201.Deferred<EntityDefinition, EntityType, net.minecraft.world.entity.EntityType<?>> entities() { return ENTITIES; }

    static void bindAll() {
        for (var e : ENTITIES.pending.entrySet()) {
            Identifier id = e.getKey();
            EntityDefinition d = e.getValue();
            DEFINITIONS.put(id, d);
            MobCategory cat = category(d.category());
            net.minecraft.world.entity.EntityType<?> type;
            if (d.kind() == EntityDefinition.Kind.PROJECTILE) {
                var builder = net.minecraft.world.entity.EntityType.Builder.<KeystoneProjectile>of(
                        (t, level) -> new KeystoneProjectile((net.minecraft.world.entity.EntityType<KeystoneProjectile>) t, level, d, id), cat)
                        .sized(d.width(), d.height())
                        .clientTrackingRange(4)
                        .updateInterval(10);
                if (d.fireImmune()) builder.fireImmune();
                type = builder.build(id.toString());
            } else {
                var builder = net.minecraft.world.entity.EntityType.Builder.<KeystoneMob>of(
                        (t, level) -> new KeystoneMob((net.minecraft.world.entity.EntityType<KeystoneMob>) t, level, d, id), cat)
                        .sized(d.width(), d.height())
                        .clientTrackingRange(8);
                if (d.fireImmune()) builder.fireImmune();
                type = builder.build(id.toString());
                ATTRIBUTES.put((net.minecraft.world.entity.EntityType<? extends LivingEntity>) type, attributesOf(d));
            }
            ResourceKey<net.minecraft.world.entity.EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Wrappers.mc(id));
            net.minecraft.core.Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
            ENTITIES.bound.put(id, new TypeW(type, id));
            if (d.hasSpawnEgg()) registerEgg(id, type, d);
            if (d.kind() == EntityDefinition.Kind.MOB) registerPlacement(type);
            if (d.naturalWeight() > 0) NATURAL.add(new NaturalRule(type, cat, d.naturalWeight(), d.naturalMin(), d.naturalMax(), List.copyOf(d.naturalBiomes())));
        }
    }

    private static void registerEgg(Identifier entityId, net.minecraft.world.entity.EntityType<?> type, EntityDefinition d) {
        Identifier eggId = Identifier.of(entityId.namespace(), entityId.path() + "_spawn_egg");
        ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, Wrappers.mc(eggId));
        @SuppressWarnings("unchecked")
        Item egg = new SpawnEggItem((net.minecraft.world.entity.EntityType<? extends Mob>) type,
                d.eggBackground(), d.eggHighlight(), new Item.Properties());
        net.minecraft.core.Registry.register(BuiltInRegistries.ITEM, ik, egg);
        Runtime1201.ITEMS.bound.put(eggId, new Wrappers.ItemW(egg));
        Runtime1201.TAB_ADDITIONS.computeIfAbsent(Runtime1201.vanillaTab(CreativeTabs.MISC), k -> new ArrayList<>()).add(egg);
    }

    private static void registerPlacement(net.minecraft.world.entity.EntityType<?> type) {
        try {
            var m = net.minecraft.world.entity.SpawnPlacements.class.getDeclaredMethod("register",
                    net.minecraft.world.entity.EntityType.class,
                    net.minecraft.world.entity.SpawnPlacements.Type.class,
                    net.minecraft.world.level.levelgen.Heightmap.Types.class,
                    net.minecraft.world.entity.SpawnPlacements.SpawnPredicate.class);
            m.setAccessible(true);
            m.invoke(null, type, net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (net.minecraft.world.entity.SpawnPlacements.SpawnPredicate<KeystoneMob>)
                            (et, level, reason, pos, random) -> net.minecraft.world.entity.Mob.checkMobSpawnRules(et, level, reason, pos, random));
        } catch (Throwable t) {
            KeystoneLoader.log("WARN could not register spawn placement for " + type + ": " + t);
        }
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

    /** Biome currently being filled by NaturalSpawner; null outside a spawn pass. */
    public static final ThreadLocal<Identifier> CURRENT_BIOME = new ThreadLocal<>();

    /** Appends Keystone natural-spawn entries for the given category, filtered by CURRENT_BIOME. */
    public static WeightedRandomList<MobSpawnSettings.SpawnerData> withNatural(WeightedRandomList<MobSpawnSettings.SpawnerData> current, MobCategory category) {
        return withNatural(current, category, CURRENT_BIOME.get());
    }

    /**
     * Appends Keystone natural-spawn entries for the given category and biome.
     * A biome-restricted rule is skipped when biome is null.
     */
    public static WeightedRandomList<MobSpawnSettings.SpawnerData> withNatural(WeightedRandomList<MobSpawnSettings.SpawnerData> current, MobCategory category, Identifier biome) {
        List<dev.keystone.api.worldgen.BiomeModification> biomeMods = biome == null ? null : Biomes1201.SPAWNS.get(biome);
        if (NATURAL.isEmpty() && biomeMods == null) return current;
        List<MobSpawnSettings.SpawnerData> list = new ArrayList<>(current.unwrap());
        boolean added = false;
        if (biomeMods != null) for (dev.keystone.api.worldgen.BiomeModification m : biomeMods) {
            if (m.category() != null && category(m.category()) != category) continue;
            var t = BuiltInRegistries.ENTITY_TYPE.getOptional(Wrappers.mc(m.target()));
            if (t.isEmpty()) continue;
            if (m.kind() == dev.keystone.api.worldgen.BiomeModification.Kind.ADD_SPAWN) {
                if (m.category() == null) continue;
                list.add(new MobSpawnSettings.SpawnerData(t.get(), m.weight(), m.min(), m.max()));
                added = true;
            } else if (list.removeIf(w -> w.type == t.get())) added = true;
        }
        for (NaturalRule rule : NATURAL) {
            if (rule.category != category) continue;
            if (!rule.biomes.isEmpty()) {
                if (biome == null || !rule.biomes.contains(biome)) continue;
            }
            list.add(new MobSpawnSettings.SpawnerData(rule.type, rule.weight, rule.min, rule.max));
            added = true;
        }
        return added ? WeightedRandomList.create(list) : current;
    }

    public static Identifier biomeId(net.minecraft.core.Holder<?> holder) {
        if (holder == null) return null;
        return holder.unwrapKey().map(k -> Wrappers.id(k.location())).orElse(null);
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
        var vanilla = BuiltInRegistries.ENTITY_TYPE.get(Wrappers.mc(type));
        if (vanilla == null) return null;
        net.minecraft.world.entity.Entity e = vanilla.create(level);
        if (e == null) return null;
        e.moveTo(x, y, z, 0, 0);
        if (!level.addFreshEntity(e)) return null;
        return wrap(e);
    }

    static dev.keystone.api.entity.Entity shootEntity(dev.keystone.api.entity.Player player, Identifier type, double speed) {
        if (player == null || !(player.world() instanceof Wrappers.WorldW ww)) return null;
        ServerLevel level = ww.mc();
        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(Wrappers.mc(type))) return null;
        var vanilla = BuiltInRegistries.ENTITY_TYPE.get(Wrappers.mc(type));
        if (vanilla == null) return null;
        net.minecraft.world.entity.Entity e = vanilla.create(level);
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
        e.moveTo(x, y, z, (float) yaw, (float) pitch);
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
