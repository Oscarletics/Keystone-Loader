package dev.keystone.api.registry;

import dev.keystone.api.block.Block;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.gui.MenuDefinition;
import dev.keystone.api.gui.MenuType;
import dev.keystone.api.effect.MobEffect;
import dev.keystone.api.effect.MobEffectDefinition;
import dev.keystone.api.item.Item;
import dev.keystone.api.item.ItemDefinition;
import dev.keystone.api.particle.ParticleDefinition;
import dev.keystone.api.particle.ParticleType;
import dev.keystone.api.sound.SoundDefinition;
import dev.keystone.api.sound.SoundEvent;
import dev.keystone.api.entity.EntityDefinition;
import dev.keystone.api.entity.EntityType;
import dev.keystone.api.spi.KeystoneRuntime;

/** Entry point to the built-in registries. */
public final class Registries {
    private Registries() {}
    /**
     * @return the block registry
     */
    public static Registry<BlockDefinition, Block> blocks() { return KeystoneRuntime.get().blocks(); }
    /**
     * @return the item registry
     */
    public static Registry<ItemDefinition, Item> items() { return KeystoneRuntime.get().items(); }
    /**
     * @return the container menu registry
     */
    public static Registry<MenuDefinition, MenuType> menus() { return KeystoneRuntime.get().menus(); }
    /**
     * @return the sound-event registry
     */
    public static Registry<SoundDefinition, SoundEvent> sounds() { return KeystoneRuntime.get().sounds(); }
    /**
     * @return the mob-effect registry
     */
    public static Registry<MobEffectDefinition, MobEffect> effects() { return KeystoneRuntime.get().effects(); }
    /**
     * @return the particle-type registry
     */
    public static Registry<ParticleDefinition, ParticleType> particles() { return KeystoneRuntime.get().particles(); }
    /**
     * @return the entity-type registry
     */
    public static Registry<EntityDefinition, EntityType> entities() { return KeystoneRuntime.get().entities(); }
    /**
     * @return enchantments (data-driven on 1.21+, registered classes on 1.20.1)
     */
    public static Registry<dev.keystone.api.enchantment.EnchantmentDefinition, dev.keystone.api.enchantment.Enchantment> enchantments() { return KeystoneRuntime.get().enchantments(); }
}


