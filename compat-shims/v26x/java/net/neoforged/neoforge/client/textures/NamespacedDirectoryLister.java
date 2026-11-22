package net.neoforged.neoforge.client.textures;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/** NeoForge atlas source that lists textures under one namespace (used by Sophisticated Backpacks). */
public record NamespacedDirectoryLister(String namespace, String sourcePath, String idPrefix) implements SpriteSource {
    public static final Identifier ID = Identifier.fromNamespaceAndPath("neoforge", "namespaced_directory");
    public static final MapCodec<NamespacedDirectoryLister> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("namespace").forGetter(NamespacedDirectoryLister::namespace),
            Codec.STRING.fieldOf("source").forGetter(NamespacedDirectoryLister::sourcePath),
            Codec.STRING.fieldOf("prefix").forGetter(NamespacedDirectoryLister::idPrefix)
    ).apply(i, NamespacedDirectoryLister::new));

    @Override
    public void run(ResourceManager manager, SpriteSource.Output output) {
        FileToIdConverter conv = new FileToIdConverter("textures/" + sourcePath, ".png");
        conv.listMatchingResources(manager).forEach((file, resource) -> {
            if (file.getNamespace().equals(namespace))
                output.add(conv.fileToId(file).withPrefix(idPrefix), resource);
        });
    }

    @Override
    public MapCodec<? extends SpriteSource> codec() { return CODEC; }
}
