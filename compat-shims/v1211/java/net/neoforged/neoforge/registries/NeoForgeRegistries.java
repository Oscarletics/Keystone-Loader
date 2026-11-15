package net.neoforged.neoforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.resources.*;
import net.neoforged.neoforge.attachment.AttachmentType;
import dev.keystone.compat.neoforge.ModRegistries;
/** NeoForge's own registries; Keystone keeps them server-local (not synced). */
//26x @dev.keystone.compat.StubRest
public class NeoForgeRegistries {
    public static final class Keys {
        private Keys() {}
        private static <T> ResourceKey<Registry<T>> k(String n) { return ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("neoforge", n)); }
        public static final ResourceKey<Registry<AttachmentType<?>>> ATTACHMENT_TYPES = k("attachment_types");
        public static final ResourceKey<Registry<net.minecraft.network.syncher.EntityDataSerializer<?>>> ENTITY_DATA_SERIALIZERS = k("entity_data_serializers");
        public static final ResourceKey<Registry<com.mojang.serialization.MapCodec<?>>> GLOBAL_LOOT_MODIFIER_SERIALIZERS = k("global_loot_modifier_serializers");
        public static final ResourceKey<Registry<com.mojang.serialization.MapCodec<?>>> BIOME_MODIFIER_SERIALIZERS = k("biome_modifier_serializers");
        public static final ResourceKey<Registry<com.mojang.serialization.MapCodec<?>>> STRUCTURE_MODIFIER_SERIALIZERS = k("structure_modifier_serializers");
        public static final ResourceKey<Registry<com.mojang.serialization.MapCodec<?>>> CONDITION_CODECS = k("condition_codecs");
        public static final ResourceKey<Registry<Object>> INGREDIENT_TYPES = k("ingredient_serializer");
        public static final ResourceKey<Registry<Object>> FLUID_TYPES = k("fluid_type");
        public static final ResourceKey<Registry<Object>> BIOME_MODIFIERS = k("biome_modifier");
        public static final ResourceKey<Registry<Object>> STRUCTURE_MODIFIERS = k("structure_modifier");
        public static final ResourceKey<Registry<Object>> HOLDER_SET_TYPES = k("holder_set_type");
        public static final ResourceKey<Registry<Object>> FLUID_INGREDIENT_TYPES = k("fluid_ingredient_type");
        public static final ResourceKey<Registry<Object>> DISPLAY_CONTEXTS = k("display_contexts");
    }
    public static final Registry<AttachmentType<?>> ATTACHMENT_TYPES = ModRegistries.get(Keys.ATTACHMENT_TYPES);
    public static final Registry<net.minecraft.network.syncher.EntityDataSerializer<?>> ENTITY_DATA_SERIALIZERS = ModRegistries.get(Keys.ENTITY_DATA_SERIALIZERS);
    public static final Registry<com.mojang.serialization.MapCodec<?>> GLOBAL_LOOT_MODIFIER_SERIALIZERS = ModRegistries.get(Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS);
    public static final Registry<com.mojang.serialization.MapCodec<?>> BIOME_MODIFIER_SERIALIZERS = ModRegistries.get(Keys.BIOME_MODIFIER_SERIALIZERS);
    public static final Registry<com.mojang.serialization.MapCodec<?>> CONDITION_SERIALIZERS = ModRegistries.get(Keys.CONDITION_CODECS);
    public static final Registry<com.mojang.serialization.MapCodec<?>> STRUCTURE_MODIFIER_SERIALIZERS = ModRegistries.get(Keys.STRUCTURE_MODIFIER_SERIALIZERS);
    public static final Registry<Object> FLUID_TYPES = ModRegistries.get(Keys.FLUID_TYPES);
    public static final Registry<Object> HOLDER_SET_TYPES = ModRegistries.get(Keys.HOLDER_SET_TYPES);
    public static final Registry<Object> INGREDIENT_TYPES = ModRegistries.get(Keys.INGREDIENT_TYPES);
    public static final Registry<Object> FLUID_INGREDIENT_TYPES = ModRegistries.get(Keys.FLUID_INGREDIENT_TYPES);
}
