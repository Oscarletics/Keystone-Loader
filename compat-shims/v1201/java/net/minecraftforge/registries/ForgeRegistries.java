package net.minecraftforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.alchemy.Potion;
/** Forge's registry views (built-in registries only). */
public class ForgeRegistries {
    public static final IForgeRegistry<Item> ITEMS = new ForgeRegistry<>(Registries.ITEM);
    public static final IForgeRegistry<Block> BLOCKS = new ForgeRegistry<>(Registries.BLOCK);
    public static final IForgeRegistry<Fluid> FLUIDS = new ForgeRegistry<>(Registries.FLUID);
    public static final IForgeRegistry<EntityType<?>> ENTITY_TYPES = new ForgeRegistry<>(Registries.ENTITY_TYPE);
    public static final IForgeRegistry<BlockEntityType<?>> BLOCK_ENTITY_TYPES = new ForgeRegistry<>(Registries.BLOCK_ENTITY_TYPE);
    public static final IForgeRegistry<MenuType<?>> MENU_TYPES = new ForgeRegistry<>(Registries.MENU);
    public static final IForgeRegistry<SoundEvent> SOUND_EVENTS = new ForgeRegistry<>(Registries.SOUND_EVENT);
    public static final IForgeRegistry<ParticleType<?>> PARTICLE_TYPES = new ForgeRegistry<>(Registries.PARTICLE_TYPE);
    public static final IForgeRegistry<MobEffect> MOB_EFFECTS = new ForgeRegistry<>(Registries.MOB_EFFECT);
    public static final IForgeRegistry<Enchantment> ENCHANTMENTS = new ForgeRegistry<>(Registries.ENCHANTMENT);
    public static final IForgeRegistry<RecipeSerializer<?>> RECIPE_SERIALIZERS = new ForgeRegistry<>(Registries.RECIPE_SERIALIZER);
    public static final IForgeRegistry<RecipeType<?>> RECIPE_TYPES = new ForgeRegistry<>(Registries.RECIPE_TYPE);
    public static final IForgeRegistry<Attribute> ATTRIBUTES = new ForgeRegistry<>(Registries.ATTRIBUTE);
    public static final IForgeRegistry<Potion> POTIONS = new ForgeRegistry<>(Registries.POTION);
    public static final class Keys {
        public static final ResourceKey<Registry<Item>> ITEMS = Registries.ITEM;
        public static final ResourceKey<Registry<Block>> BLOCKS = Registries.BLOCK;
        public static final ResourceKey<Registry<Fluid>> FLUIDS = Registries.FLUID;
        public static final ResourceKey<Registry<EntityType<?>>> ENTITY_TYPES = Registries.ENTITY_TYPE;
        public static final ResourceKey<Registry<BlockEntityType<?>>> BLOCK_ENTITY_TYPES = Registries.BLOCK_ENTITY_TYPE;
        public static final ResourceKey<Registry<MenuType<?>>> MENU_TYPES = Registries.MENU;
        public static final ResourceKey<Registry<SoundEvent>> SOUND_EVENTS = Registries.SOUND_EVENT;
        public static final ResourceKey<Registry<ParticleType<?>>> PARTICLE_TYPES = Registries.PARTICLE_TYPE;
        public static final ResourceKey<Registry<MobEffect>> MOB_EFFECTS = Registries.MOB_EFFECT;
        public static final ResourceKey<Registry<Enchantment>> ENCHANTMENTS = Registries.ENCHANTMENT;
        public static final ResourceKey<Registry<RecipeSerializer<?>>> RECIPE_SERIALIZERS = Registries.RECIPE_SERIALIZER;
        public static final ResourceKey<Registry<RecipeType<?>>> RECIPE_TYPES = Registries.RECIPE_TYPE;
        public static final ResourceKey<Registry<Attribute>> ATTRIBUTES = Registries.ATTRIBUTE;
        public static final ResourceKey<Registry<Potion>> POTIONS = Registries.POTION;
    }
}
