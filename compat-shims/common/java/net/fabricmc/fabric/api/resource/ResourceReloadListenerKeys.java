package net.fabricmc.fabric.api.resource;

import net.minecraft.resources.ResourceLocation;

/** Ids of vanilla reload listeners, for dependencies (Keystone does not reorder listeners). */
public final class ResourceReloadListenerKeys {
    private ResourceReloadListenerKeys() {}
    public static final ResourceLocation SOUNDS = ResourceLocation.tryParse("minecraft:sounds"), FONTS = ResourceLocation.tryParse("minecraft:fonts"),
            MODELS = ResourceLocation.tryParse("minecraft:models"), LANGUAGES = ResourceLocation.tryParse("minecraft:languages"), TEXTURES = ResourceLocation.tryParse("minecraft:textures"),
            TAGS = ResourceLocation.tryParse("minecraft:tags"), RECIPES = ResourceLocation.tryParse("minecraft:recipes"), ADVANCEMENTS = ResourceLocation.tryParse("minecraft:advancements"),
            FUNCTIONS = ResourceLocation.tryParse("minecraft:functions"), LOOT_TABLES = ResourceLocation.tryParse("minecraft:loot_tables");
}
