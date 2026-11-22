package dev.keystone.compat.mixin.neo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** NeoForge Minecraft.getBlockModelResolver(); vanilla keeps the resolver only as a constructor local. */
@Mixin(Minecraft.class)
public abstract class MinecraftBlockModelResolverMixin {
    @Unique private BlockModelResolver keystone$blockModelResolver;

    public BlockModelResolver getBlockModelResolver() {
        if (keystone$blockModelResolver == null)
            keystone$blockModelResolver = new BlockModelResolver(((Minecraft) (Object) this).getModelManager());
        return keystone$blockModelResolver;
    }
}
