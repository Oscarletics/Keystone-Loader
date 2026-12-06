package dev.keystone.adapter.v1211;

import dev.keystone.api.Identifier;
import dev.keystone.api.enchantment.Enchantment;
import dev.keystone.api.enchantment.EnchantmentDefinition;
import dev.keystone.api.registry.Registry;
import dev.keystone.api.registry.RegistryRef;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import java.util.*;

/**
 * Enchantments on 26.x: definitions are written as data ({@code keystone/generated}); levels and books use the
 * live registry; damage bonus, hit and protection hooks run from {@link Hooks#onDamage}.
 */
public final class Enchant1211 {
    private Enchant1211() {}

    record EnchW(Identifier id, int maxLevel, EnchantmentDefinition definition) implements Enchantment {}

    static final Map<Identifier, EnchantmentDefinition> DEFS = new LinkedHashMap<>();

    static final Registry<EnchantmentDefinition, Enchantment> REGISTRY = new Registry<>() {
        @Override public Identifier id() { return Identifier.of("minecraft", "enchantment"); }
        @Override public RegistryRef<Enchantment> register(String path, EnchantmentDefinition def) {
            Identifier key = Identifier.of(Runtime1211.currentMod, path);
            if (Runtime1211.frozen) throw new IllegalStateException("Registries are frozen; register " + key + " during init");
            if (DEFS.putIfAbsent(key, Objects.requireNonNull(def)) != null) throw new IllegalArgumentException("Duplicate registration " + key);
            EnchW w = new EnchW(key, def.maxLevel(), def);
            return new RegistryRef<>() {
                public Identifier id() { return key; }
                public boolean isBound() { return true; }
                public Enchantment get() { return w; }
                @Override public String toString() { return "RegistryRef[" + key + "]"; }
            };
        }
        @Override public Optional<Enchantment> get(Identifier id) {
            EnchantmentDefinition d = DEFS.get(id);
            if (d != null) return Optional.of(new EnchW(id, d.maxLevel(), d));
            return holder(id).map(h -> new EnchW(id, h.value().getMaxLevel(), null));
        }
    };

    static RegistryAccess access() {
        MinecraftServer s = Sync1211.server;
        if (s != null && s.isSameThread()) return s.registryAccess();
        if (Context1211.SIDE == dev.keystone.api.Side.CLIENT) {
            RegistryAccess c = ClientAccess.registryAccess();
            if (c != null) return c;
        }
        return s == null ? null : s.registryAccess();
    }

    /** Kept separate so the dedicated server never loads client classes. */
    static final class ClientAccess {
        static RegistryAccess registryAccess() {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            return mc == null || mc.level == null ? null : mc.level.registryAccess();
        }
    }

    static Optional<Holder.Reference<net.minecraft.world.item.enchantment.Enchantment>> holder(Identifier id) {
        RegistryAccess ra = access();
        if (ra == null) return Optional.empty();
        return ra.lookupOrThrow(Registries.ENCHANTMENT).get(ResourceKey.create(Registries.ENCHANTMENT, Wrappers.mc(id)));
    }

    static net.minecraft.world.item.ItemStack mc(dev.keystone.api.item.ItemStack s) {
        if (s instanceof Wrappers.StackW w) return w.mc();
        throw new IllegalArgumentException("not a 26.x item stack: " + s);
    }

    /** Enchantments on the stack plus those stored in an enchanted book. */
    static List<net.minecraft.world.item.enchantment.ItemEnchantments> sets(net.minecraft.world.item.ItemStack stack) {
        List<net.minecraft.world.item.enchantment.ItemEnchantments> l = new ArrayList<>(2);
        l.add(stack.getEnchantments());
        var stored = stack.get(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS);
        if (stored != null) l.add(stored);
        return l;
    }

    static int level(net.minecraft.world.item.ItemStack stack, Identifier id) {
        if (stack.isEmpty()) return 0;
        for (var set : sets(stack))
            for (var e : set.entrySet()) {
                Identifier k = Entities1211.biomeId(e.getKey());
                if (id.equals(k)) return e.getIntValue();
            }
        return 0;
    }

    static int level(dev.keystone.api.item.ItemStack stack, Identifier id) { return level(mc(stack), id); }

    static boolean canEnchant(dev.keystone.api.item.ItemStack stack, Identifier id) {
        var h = holder(id);
        return h.isPresent() && h.get().value().canEnchant(mc(stack));
    }

    static boolean enchant(dev.keystone.api.item.ItemStack stack, Identifier id, int lvl) {
        var h = holder(id);
        if (h.isEmpty()) return false;
        mc(stack).enchant(h.get(), lvl);
        return true;
    }

    static Map<Identifier, Integer> all(dev.keystone.api.item.ItemStack stack) {
        Map<Identifier, Integer> m = new LinkedHashMap<>();
        for (var set : sets(mc(stack)))
            for (var e : set.entrySet()) {
                Identifier k = Entities1211.biomeId(e.getKey());
                if (k != null) m.put(k, e.getIntValue());
            }
        return m;
    }

    static dev.keystone.api.item.ItemStack book(Identifier id, int lvl) {
        var h = holder(id);
        if (h.isEmpty()) throw new IllegalArgumentException("Unknown enchantment " + id);
        return new Wrappers.StackW(net.minecraft.world.item.EnchantedBookItem.createForEnchantment(
                new net.minecraft.world.item.enchantment.EnchantmentInstance(h.get(), lvl)));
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
