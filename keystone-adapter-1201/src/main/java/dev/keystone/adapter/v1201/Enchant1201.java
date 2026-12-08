package dev.keystone.adapter.v1201;

import dev.keystone.api.Identifier;
import dev.keystone.api.enchantment.Enchantment;
import dev.keystone.api.enchantment.EnchantmentDefinition;
import dev.keystone.api.enchantment.EnchantmentTarget;
import dev.keystone.api.registry.Registry;
import dev.keystone.api.registry.RegistryRef;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.*;

/**
 * Enchantments on 1.20.1, which has no data-driven enchantments: each definition becomes an {@link
 * net.minecraft.world.item.enchantment.Enchantment} subclass registered with the game's registry. Damage bonus,
 * hit and protection hooks run from {@link Hooks#onDamage} like on the other versions.
 */
public final class Enchant1201 {
    private Enchant1201() {}

    record EnchW(Identifier id, int maxLevel, EnchantmentDefinition definition) implements Enchantment {}

    static final Map<Identifier, EnchantmentDefinition> DEFS = new LinkedHashMap<>();
    static final Map<Identifier, KeystoneEnchantment> BOUND = new LinkedHashMap<>();

    static final Registry<EnchantmentDefinition, Enchantment> REGISTRY = new Registry<>() {
        @Override public Identifier id() { return Identifier.of("minecraft", "enchantment"); }
        @Override public RegistryRef<Enchantment> register(String path, EnchantmentDefinition def) {
            Identifier key = Identifier.of(Runtime1201.currentMod, path);
            if (Runtime1201.frozen) throw new IllegalStateException("Registries are frozen; register " + key + " during init");
            if (DEFS.putIfAbsent(key, Objects.requireNonNull(def)) != null) throw new IllegalArgumentException("Duplicate registration " + key);
            EnchW w = new EnchW(key, def.maxLevel(), def);
            return new RegistryRef<>() {
                public Identifier id() { return key; }
                public boolean isBound() { return BOUND.containsKey(key); }
                public Enchantment get() { return w; }
                @Override public String toString() { return "RegistryRef[" + key + "]"; }
            };
        }
        @Override public Optional<Enchantment> get(Identifier id) {
            EnchantmentDefinition d = DEFS.get(id);
            if (d != null) return Optional.of(new EnchW(id, d.maxLevel(), d));
            return game(id).map(e -> new EnchW(id, e.getMaxLevel(), null));
        }
    };

    static EnchantmentCategory category(EnchantmentTarget t) {
        switch (t) {
            case MINING: return EnchantmentCategory.DIGGER;
            case ARMOR: return EnchantmentCategory.ARMOR;
            case HEAD: return EnchantmentCategory.ARMOR_HEAD;
            case CHEST: return EnchantmentCategory.ARMOR_CHEST;
            case LEGS: return EnchantmentCategory.ARMOR_LEGS;
            case FEET: return EnchantmentCategory.ARMOR_FEET;
            case BOW: return EnchantmentCategory.BOW;
            case CROSSBOW: return EnchantmentCategory.CROSSBOW;
            case TRIDENT: return EnchantmentCategory.TRIDENT;
            case FISHING_ROD: return EnchantmentCategory.FISHING_ROD;
            case WEAPON: return EnchantmentCategory.WEAPON;
            default: return EnchantmentCategory.BREAKABLE;
        }
    }

    static EquipmentSlot[] slots(EnchantmentTarget t) {
        switch (t) {
            case HEAD: return new EquipmentSlot[]{EquipmentSlot.HEAD};
            case CHEST: return new EquipmentSlot[]{EquipmentSlot.CHEST};
            case LEGS: return new EquipmentSlot[]{EquipmentSlot.LEGS};
            case FEET: return new EquipmentSlot[]{EquipmentSlot.FEET};
            case ARMOR: return ARMOR;
            default: return new EquipmentSlot[]{EquipmentSlot.MAINHAND};
        }
    }

    /** The nearest of the four 1.20.1 rarities (shown by mods that read it); selection itself uses the exact weight, see {@link #exactWeight}. */
    static net.minecraft.world.item.enchantment.Enchantment.Rarity rarity(int weight) {
        if (weight >= 8) return net.minecraft.world.item.enchantment.Enchantment.Rarity.COMMON;
        if (weight >= 4) return net.minecraft.world.item.enchantment.Enchantment.Rarity.UNCOMMON;
        if (weight >= 2) return net.minecraft.world.item.enchantment.Enchantment.Rarity.RARE;
        return net.minecraft.world.item.enchantment.Enchantment.Rarity.VERY_RARE;
    }

    /** A Keystone enchantment as a 1.20.1 enchantment. */
    static final class KeystoneEnchantment extends net.minecraft.world.item.enchantment.Enchantment {
        final Identifier id; final EnchantmentDefinition def;
        KeystoneEnchantment(Identifier id, EnchantmentDefinition def) {
            super(rarity(def.weight()), category(def.target()), slots(def.target()));
            this.id = id; this.def = def;
        }
        @Override public int getMaxLevel() { return def.maxLevel(); }
        @Override public int getMinCost(int level) { return def.minCostBase() + (level - 1) * def.minCostPerLevel(); }
        @Override public int getMaxCost(int level) { return def.maxCostBase() + (level - 1) * def.maxCostPerLevel(); }
        @Override public boolean isTreasureOnly() { return def.treasure(); }
        @Override public boolean isCurse() { return def.curse(); }
        @Override public boolean isTradeable() { return def.tradeable(); }
        @Override public boolean isDiscoverable() { return def.discoverable(); }
        @Override protected boolean checkCompatibility(net.minecraft.world.item.enchantment.Enchantment other) {
            if (!super.checkCompatibility(other)) return false;
            var key = BuiltInRegistries.ENCHANTMENT.getKey(other);
            if (key == null) return true;
            for (String ex : def.exclusiveWith()) {
                if (ex.startsWith("#")) {
                    if (EnchantTags1201.contains(Identifier.parse(ex.substring(1)), Wrappers.id(key))) return false;
                } else if (key.toString().equals(ex)) return false;
            }
            return true;
        }
    }

    /**
     * The weight enchanting and loot use for an enchantment: a Keystone enchantment's exact weight (1.20.1 only
     * knows four rarities), or -1 for any other enchantment, which keeps its vanilla rarity weight.
     * @param e an enchantment
     * @return the exact weight or -1
     */
    public static int exactWeight(net.minecraft.world.item.enchantment.Enchantment e) {
        return e instanceof KeystoneEnchantment k ? Math.max(1, k.def.weight()) : -1;
    }

    /** Registers every definition with the game; called from {@link Runtime1201#bindAll}. */
    static void bindAll() {
        for (Map.Entry<Identifier, EnchantmentDefinition> e : DEFS.entrySet()) {
            KeystoneEnchantment k = new KeystoneEnchantment(e.getKey(), e.getValue());
            net.minecraft.core.Registry.register(BuiltInRegistries.ENCHANTMENT, ResourceKey.create(Registries.ENCHANTMENT, Wrappers.mc(e.getKey())), k);
            BOUND.put(e.getKey(), k);
        }
        EnchantTags1201.reset();
    }

    static net.minecraft.core.RegistryAccess access() {
        net.minecraft.server.MinecraftServer s = Sync1201.server;
        if (s != null && s.isSameThread()) return s.registryAccess();
        if (Context1201.SIDE == dev.keystone.api.Side.CLIENT) {
            net.minecraft.core.RegistryAccess c = ClientAccess.registryAccess();
            if (c != null) return c;
        }
        return s == null ? null : s.registryAccess();
    }

    /** Kept separate so the dedicated server never loads client classes. */
    static final class ClientAccess {
        static net.minecraft.core.RegistryAccess registryAccess() {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            return mc == null || mc.level == null ? null : mc.level.registryAccess();
        }
    }

    static Optional<net.minecraft.world.item.enchantment.Enchantment> game(Identifier id) {
        return BuiltInRegistries.ENCHANTMENT.getOptional(Wrappers.mc(modernId(id)));
    }

    /**
     * Vanilla renamed some enchantments after 1.20.1: Sweeping Edge is {@code minecraft:sweeping} on 1.20.1 but
     * {@code minecraft:sweeping_edge} on 1.21 and later. Mods use the newer name everywhere, so the old id is looked up here.
     */
    static Identifier modernId(Identifier id) {
        if (id.toString().equals("minecraft:sweeping_edge")) return Identifier.parse("minecraft:sweeping");
        return id;
    }

    /** Kept for parity with the other adapters (the registry is static on 1.20.1). */
    static Optional<net.minecraft.world.item.enchantment.Enchantment> holder(Identifier id) { return game(id); }

    static net.minecraft.world.item.ItemStack mc(dev.keystone.api.item.ItemStack s) {
        if (s instanceof Wrappers.StackW w) return w.mc();
        throw new IllegalArgumentException("not a 1.20.1 item stack: " + s);
    }

    static int level(net.minecraft.world.item.ItemStack stack, Identifier id) {
        if (stack.isEmpty()) return 0;
        var e = game(id);
        if (e.isEmpty()) return 0;
        Integer l = EnchantmentHelper.getEnchantments(stack).get(e.get());
        return l == null ? 0 : l;
    }

    static int level(dev.keystone.api.item.ItemStack stack, Identifier id) { return level(mc(stack), id); }

    static boolean canEnchant(dev.keystone.api.item.ItemStack stack, Identifier id) {
        var e = game(id);
        return e.isPresent() && e.get().canEnchant(mc(stack));
    }

    static boolean enchant(dev.keystone.api.item.ItemStack stack, Identifier id, int lvl) {
        var e = game(id);
        if (e.isEmpty()) return false;
        net.minecraft.world.item.ItemStack s = mc(stack);
        if (s.is(net.minecraft.world.item.Items.ENCHANTED_BOOK))
            net.minecraft.world.item.EnchantedBookItem.addEnchantment(s, new net.minecraft.world.item.enchantment.EnchantmentInstance(e.get(), lvl));
        else s.enchant(e.get(), lvl);
        return true;
    }

    static Map<Identifier, Integer> all(dev.keystone.api.item.ItemStack stack) {
        Map<Identifier, Integer> m = new LinkedHashMap<>();
        for (Map.Entry<net.minecraft.world.item.enchantment.Enchantment, Integer> e : EnchantmentHelper.getEnchantments(mc(stack)).entrySet()) {
            var k = BuiltInRegistries.ENCHANTMENT.getKey(e.getKey());
            if (k != null) m.put(Wrappers.id(k), e.getValue());
        }
        return m;
    }

    static dev.keystone.api.item.ItemStack book(Identifier id, int lvl) {
        var e = game(id);
        if (e.isEmpty()) throw new IllegalArgumentException("Unknown enchantment " + id);
        return new Wrappers.StackW(net.minecraft.world.item.EnchantedBookItem.createForEnchantment(
                new net.minecraft.world.item.enchantment.EnchantmentInstance(e.get(), lvl)));
    }

    static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    static dev.keystone.api.entity.LivingEntity living(LivingEntity e) {
        return e instanceof net.minecraft.server.level.ServerPlayer p ? new Wrappers.PlayerW(p) : new Wrappers.LivingW(e);
    }

    /** Applies damage bonus (attacker's main hand) and protection (victim's armor). */
    static float modifyDamage(LivingEntity victim, net.minecraft.world.damagesource.DamageSource src, float amount) {
        if (DEFS.isEmpty()) return amount;
        try {
            if (src.getEntity() instanceof LivingEntity attacker && src.getDirectEntity() == attacker) {
                var weapon = attacker.getMainHandItem();
                for (var e : DEFS.entrySet()) {
                    if (e.getValue().damageBonus() == null) continue;
                    int lvl = level(weapon, e.getKey());
                    if (lvl > 0) amount += e.getValue().damageBonus().bonus(lvl, living(victim));
                }
            }
            float red = 0;
            for (var e : DEFS.entrySet()) {
                if (e.getValue().protection() == null) continue;
                int lvl = 0;
                for (EquipmentSlot slot : ARMOR) lvl += level(victim.getItemBySlot(slot), e.getKey());
                if (lvl > 0) red += Math.max(0f, e.getValue().protection().reduction(lvl, new Wrappers.DamageW(src)));
            }
            if (red > 0) amount *= 1f - Math.min(0.8f, red);
        } catch (RuntimeException ex) {
            dev.keystone.loader.KeystoneLoader.log("WARN enchantment damage hook failed: " + ex);
        }
        return Math.max(0f, amount);
    }

    /** Runs onHit hooks after a melee hit landed. */
    static void afterHit(LivingEntity victim, net.minecraft.world.damagesource.DamageSource src) {
        if (DEFS.isEmpty()) return;
        if (!(src.getEntity() instanceof LivingEntity attacker) || src.getDirectEntity() != attacker) return;
        var weapon = attacker.getMainHandItem();
        for (var e : DEFS.entrySet()) {
            if (e.getValue().onHit() == null) continue;
            int lvl = level(weapon, e.getKey());
            if (lvl > 0) try { e.getValue().onHit().onHit(living(attacker), living(victim), lvl); }
            catch (RuntimeException ex) { dev.keystone.loader.KeystoneLoader.log("WARN onHit for " + e.getKey() + " failed: " + ex); }
        }
    }
}
